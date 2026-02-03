import React, { useEffect } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';
import { Translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './video-qa.reducer';

export const VideoQADetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const videoQAEntity = useAppSelector(state => state.assistantwithvideo.videoQA.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="videoQADetailsHeading">
          <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideoQa.detail.title">VideoQA</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{videoQAEntity.id}</dd>
          <dt>
            <span id="userQuestion">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideoQa.userQuestion">User Question</Translate>
            </span>
          </dt>
          <dd>{videoQAEntity.userQuestion}</dd>
          <dt>
            <span id="aiAnswer">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideoQa.aiAnswer">Ai Answer</Translate>
            </span>
          </dt>
          <dd>{videoQAEntity.aiAnswer}</dd>
          <dt>
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideoQa.video">Video</Translate>
          </dt>
          <dd>{videoQAEntity.video ? videoQAEntity.video.id : ''}</dd>
        </dl>
        <Button tag={Link} to="/assistantwithvideo/video-qa" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/assistantwithvideo/video-qa/${videoQAEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default VideoQADetail;
