import React, { useEffect } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, FormText, Row, UncontrolledTooltip } from 'reactstrap';
import { Translate, ValidatedField, ValidatedForm, translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntities as getVideos } from 'app/entities/assistantWithVideo/video/video.reducer';
import { createEntity, getEntity, reset, updateEntity } from './subtitle.reducer';

export const SubtitleUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const videos = useAppSelector(state => state.assistantwithvideo.video.entities);
  const subtitleEntity = useAppSelector(state => state.assistantwithvideo.subtitle.entity);
  const loading = useAppSelector(state => state.assistantwithvideo.subtitle.loading);
  const updating = useAppSelector(state => state.assistantwithvideo.subtitle.updating);
  const updateSuccess = useAppSelector(state => state.assistantwithvideo.subtitle.updateSuccess);

  const handleClose = () => {
    navigate(`/assistantwithvideo/subtitle${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getVideos({}));
  }, []);

  useEffect(() => {
    if (updateSuccess) {
      handleClose();
    }
  }, [updateSuccess]);

  const saveEntity = values => {
    if (values.id !== undefined && typeof values.id !== 'number') {
      values.id = Number(values.id);
    }

    const entity = {
      ...subtitleEntity,
      ...values,
      video: videos.find(it => it.id.toString() === values.video?.toString()),
    };

    if (isNew) {
      dispatch(createEntity(entity));
    } else {
      dispatch(updateEntity(entity));
    }
  };

  const defaultValues = () =>
    isNew
      ? {}
      : {
          ...subtitleEntity,
          video: subtitleEntity?.video?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="assistantWithVideoApp.assistantWithVideoSubtitle.home.createOrEditLabel" data-cy="SubtitleCreateUpdateHeading">
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoSubtitle.home.createOrEditLabel">
              Create or edit a Subtitle
            </Translate>
          </h2>
        </Col>
      </Row>
      <Row className="justify-content-center">
        <Col md="8">
          {loading ? (
            <p>Loading...</p>
          ) : (
            <ValidatedForm defaultValues={defaultValues()} onSubmit={saveEntity}>
              {!isNew ? (
                <ValidatedField
                  name="id"
                  required
                  readOnly
                  id="subtitle-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              ) : null}
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoSubtitle.content')}
                id="subtitle-content"
                name="content"
                data-cy="content"
                type="textarea"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <UncontrolledTooltip target="contentLabel">
                <Translate contentKey="assistantWithVideoApp.assistantWithVideoSubtitle.help.content" />
              </UncontrolledTooltip>
              <ValidatedField
                id="subtitle-video"
                name="video"
                data-cy="video"
                label={translate('assistantWithVideoApp.assistantWithVideoSubtitle.video')}
                type="select"
                required
              >
                <option value="" key="0" />
                {videos
                  ? videos.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/assistantwithvideo/subtitle" replace color="info">
                <FontAwesomeIcon icon="arrow-left" />
                &nbsp;
                <span className="d-none d-md-inline">
                  <Translate contentKey="entity.action.back">Back</Translate>
                </span>
              </Button>
              &nbsp;
              <Button color="primary" id="save-entity" data-cy="entityCreateSaveButton" type="submit" disabled={updating}>
                <FontAwesomeIcon icon="save" />
                &nbsp;
                <Translate contentKey="entity.action.save">Save</Translate>
              </Button>
            </ValidatedForm>
          )}
        </Col>
      </Row>
    </div>
  );
};

export default SubtitleUpdate;
