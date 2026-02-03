import React, { useEffect } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';
import { Translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './video.reducer';

export const VideoDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const videoEntity = useAppSelector(state => state.assistantwithvideo.video.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="videoDetailsHeading">
          <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideo.detail.title">Video</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{videoEntity.id}</dd>
          <dt>
            <span id="title">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideo.title">Title</Translate>
            </span>
          </dt>
          <dd>{videoEntity.title}</dd>
          <dt>
            <span id="description">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideo.description">Description</Translate>
            </span>
          </dt>
          <dd>{videoEntity.description}</dd>
          <dt>
            <span id="filePath">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideo.filePath">File Path</Translate>
            </span>
          </dt>
          <dd>{videoEntity.filePath}</dd>
          <dt>
            <span id="fileName">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideo.fileName">File Name</Translate>
            </span>
          </dt>
          <dd>{videoEntity.fileName}</dd>
          <dt>
            <span id="fileSize">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideo.fileSize">File Size</Translate>
            </span>
          </dt>
          <dd>{videoEntity.fileSize}</dd>
          <dt>
            <span id="duration">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideo.duration">Duration</Translate>
            </span>
          </dt>
          <dd>{videoEntity.duration}</dd>
          <dt>
            <span id="status">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideo.status">Status</Translate>
            </span>
          </dt>
          <dd>{videoEntity.status}</dd>
        </dl>
        <Button tag={Link} to="/assistantwithvideo/video" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/assistantwithvideo/video/${videoEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default VideoDetail;
