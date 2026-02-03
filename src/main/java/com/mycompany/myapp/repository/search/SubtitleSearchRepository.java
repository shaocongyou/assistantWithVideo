package com.mycompany.myapp.repository.search;

import co.elastic.clients.elasticsearch._types.query_dsl.QueryStringQuery;
import com.mycompany.myapp.domain.Subtitle;
import com.mycompany.myapp.repository.SubtitleRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.scheduling.annotation.Async;

/**
 * Spring Data Elasticsearch repository for the {@link Subtitle} entity.
 */
public interface SubtitleSearchRepository extends ElasticsearchRepository<Subtitle, Long>, SubtitleSearchRepositoryInternal {}

interface SubtitleSearchRepositoryInternal {
    Page<Subtitle> search(String query, Pageable pageable);

    Page<Subtitle> search(Query query);

    @Async
    void index(Subtitle entity);

    @Async
    void deleteFromIndexById(Long id);
}

class SubtitleSearchRepositoryInternalImpl implements SubtitleSearchRepositoryInternal {

    private final ElasticsearchTemplate elasticsearchTemplate;
    private final SubtitleRepository repository;

    SubtitleSearchRepositoryInternalImpl(ElasticsearchTemplate elasticsearchTemplate, SubtitleRepository repository) {
        this.elasticsearchTemplate = elasticsearchTemplate;
        this.repository = repository;
    }

    @Override
    public Page<Subtitle> search(String query, Pageable pageable) {
        NativeQuery nativeQuery = new NativeQuery(QueryStringQuery.of(qs -> qs.query(query))._toQuery());
        return search(nativeQuery.setPageable(pageable));
    }

    @Override
    public Page<Subtitle> search(Query query) {
        SearchHits<Subtitle> searchHits = elasticsearchTemplate.search(query, Subtitle.class);
        List<Subtitle> hits = searchHits.map(SearchHit::getContent).stream().toList();
        return new PageImpl<>(hits, query.getPageable(), searchHits.getTotalHits());
    }

    @Override
    public void index(Subtitle entity) {
        repository.findById(entity.getId()).ifPresent(elasticsearchTemplate::save);
    }

    @Override
    public void deleteFromIndexById(Long id) {
        elasticsearchTemplate.delete(String.valueOf(id), Subtitle.class);
    }
}
