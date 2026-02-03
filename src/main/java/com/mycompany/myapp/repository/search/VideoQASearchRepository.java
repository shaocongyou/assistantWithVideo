package com.mycompany.myapp.repository.search;

import co.elastic.clients.elasticsearch._types.query_dsl.QueryStringQuery;
import com.mycompany.myapp.domain.VideoQA;
import com.mycompany.myapp.repository.VideoQARepository;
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
 * Spring Data Elasticsearch repository for the {@link VideoQA} entity.
 */
public interface VideoQASearchRepository extends ElasticsearchRepository<VideoQA, Long>, VideoQASearchRepositoryInternal {}

interface VideoQASearchRepositoryInternal {
    Page<VideoQA> search(String query, Pageable pageable);

    Page<VideoQA> search(Query query);

    @Async
    void index(VideoQA entity);

    @Async
    void deleteFromIndexById(Long id);
}

class VideoQASearchRepositoryInternalImpl implements VideoQASearchRepositoryInternal {

    private final ElasticsearchTemplate elasticsearchTemplate;
    private final VideoQARepository repository;

    VideoQASearchRepositoryInternalImpl(ElasticsearchTemplate elasticsearchTemplate, VideoQARepository repository) {
        this.elasticsearchTemplate = elasticsearchTemplate;
        this.repository = repository;
    }

    @Override
    public Page<VideoQA> search(String query, Pageable pageable) {
        NativeQuery nativeQuery = new NativeQuery(QueryStringQuery.of(qs -> qs.query(query))._toQuery());
        return search(nativeQuery.setPageable(pageable));
    }

    @Override
    public Page<VideoQA> search(Query query) {
        SearchHits<VideoQA> searchHits = elasticsearchTemplate.search(query, VideoQA.class);
        List<VideoQA> hits = searchHits.map(SearchHit::getContent).stream().toList();
        return new PageImpl<>(hits, query.getPageable(), searchHits.getTotalHits());
    }

    @Override
    public void index(VideoQA entity) {
        repository.findById(entity.getId()).ifPresent(elasticsearchTemplate::save);
    }

    @Override
    public void deleteFromIndexById(Long id) {
        elasticsearchTemplate.delete(String.valueOf(id), VideoQA.class);
    }
}
