import React, { useEffect } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row, UncontrolledTooltip } from 'reactstrap';
import { Translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './file-node.reducer';

export const FileNodeDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const fileNodeEntity = useAppSelector(state => state.assistantwithvideo.fileNode.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="fileNodeDetailsHeading">
          <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.detail.title">FileNode</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{fileNodeEntity.id}</dd>
          <dt>
            <span id="name">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.name">Name</Translate>
            </span>
            <UncontrolledTooltip target="name">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.help.name" />
            </UncontrolledTooltip>
          </dt>
          <dd>{fileNodeEntity.name}</dd>
          <dt>
            <span id="type">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.type">Type</Translate>
            </span>
            <UncontrolledTooltip target="type">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.help.type" />
            </UncontrolledTooltip>
          </dt>
          <dd>{fileNodeEntity.type}</dd>
          <dt>
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.parent">Parent</Translate>
          </dt>
          <dd>{fileNodeEntity.parent ? fileNodeEntity.parent.id : ''}</dd>
          <dt>
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.video">Video</Translate>
          </dt>
          <dd>{fileNodeEntity.video ? fileNodeEntity.video.id : ''}</dd>
          <dt>
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.user">User</Translate>
          </dt>
          <dd>{fileNodeEntity.user ? fileNodeEntity.user.id : ''}</dd>
        </dl>
        <Button tag={Link} to="/assistantwithvideo/file-node" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/assistantwithvideo/file-node/${fileNodeEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default FileNodeDetail;
