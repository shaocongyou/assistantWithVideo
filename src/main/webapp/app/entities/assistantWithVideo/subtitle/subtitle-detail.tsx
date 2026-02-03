import React, { useEffect } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Button, Col, Row, UncontrolledTooltip } from 'reactstrap';
import { Translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntity } from './subtitle.reducer';

export const SubtitleDetail = () => {
  const dispatch = useAppDispatch();

  const { id } = useParams<'id'>();

  useEffect(() => {
    dispatch(getEntity(id));
  }, []);

  const subtitleEntity = useAppSelector(state => state.assistantwithvideo.subtitle.entity);
  return (
    <Row>
      <Col md="8">
        <h2 data-cy="subtitleDetailsHeading">
          <Translate contentKey="assistantWithVideoApp.assistantWithVideoSubtitle.detail.title">Subtitle</Translate>
        </h2>
        <dl className="jh-entity-details">
          <dt>
            <span id="id">
              <Translate contentKey="global.field.id">ID</Translate>
            </span>
          </dt>
          <dd>{subtitleEntity.id}</dd>
          <dt>
            <span id="content">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoSubtitle.content">Content</Translate>
            </span>
            <UncontrolledTooltip target="content">
              <Translate contentKey="assistantWithVideoApp.assistantWithVideoSubtitle.help.content" />
            </UncontrolledTooltip>
          </dt>
          <dd>{subtitleEntity.content}</dd>
          <dt>
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoSubtitle.video">Video</Translate>
          </dt>
          <dd>{subtitleEntity.video ? subtitleEntity.video.id : ''}</dd>
        </dl>
        <Button tag={Link} to="/assistantwithvideo/subtitle" replace color="info" data-cy="entityDetailsBackButton">
          <FontAwesomeIcon icon="arrow-left" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.back">Back</Translate>
          </span>
        </Button>
        &nbsp;
        <Button tag={Link} to={`/assistantwithvideo/subtitle/${subtitleEntity.id}/edit`} replace color="primary">
          <FontAwesomeIcon icon="pencil-alt" />{' '}
          <span className="d-none d-md-inline">
            <Translate contentKey="entity.action.edit">Edit</Translate>
          </span>
        </Button>
      </Col>
    </Row>
  );
};

export default SubtitleDetail;
