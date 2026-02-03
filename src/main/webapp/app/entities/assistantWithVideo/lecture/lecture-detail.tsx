import React, { useEffect } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';
import { TextFormat, Translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './lecture.reducer';

export const LectureDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const lectureEntity = useAppSelector(state => state.assistantwithvideo.lecture.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="lectureDetailsHeading">
          <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.detail.title">Lecture</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{lectureEntity.id}</dd>
          <dt>
            <span id="version">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.version">Version</Translate>
            </span>
          </dt>
          <dd>{lectureEntity.version}</dd>
          <dt>
            <span id="content">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.content">Content</Translate>
            </span>
          </dt>
          <dd>{lectureEntity.content}</dd>
          <dt>
            <span id="summary">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.summary">Summary</Translate>
            </span>
          </dt>
          <dd>{lectureEntity.summary}</dd>
          <dt>
            <span id="sourceType">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.sourceType">Source Type</Translate>
            </span>
          </dt>
          <dd>{lectureEntity.sourceType}</dd>
          <dt>
            <span id="relatedQaIds">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.relatedQaIds">Related Qa Ids</Translate>
            </span>
          </dt>
          <dd>{lectureEntity.relatedQaIds}</dd>
          <dt>
            <span id="createdAt">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.createdAt">Created At</Translate>
            </span>
          </dt>
          <dd>{lectureEntity.createdAt ? <TextFormat value={lectureEntity.createdAt} type="date" format={APP_DATE_FORMAT} /> : null}</dd>
          <dt>
            <span id="isLatest">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.isLatest">Is Latest</Translate>
            </span>
          </dt>
          <dd>{lectureEntity.isLatest ? 'true' : 'false'}</dd>
          <dt>
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.video">Video</Translate>
          </dt>
          <dd>{lectureEntity.video ? lectureEntity.video.id : ''}</dd>
        </dl>
        <Button tag={Link} to="/assistantwithvideo/lecture" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/assistantwithvideo/lecture/${lectureEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default LectureDetail;
