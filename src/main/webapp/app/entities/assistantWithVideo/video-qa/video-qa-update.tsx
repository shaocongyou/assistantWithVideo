import React, { useEffect } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, FormText, Row } from 'reactstrap';
import { Translate, ValidatedField, ValidatedForm, translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntities as getVideos } from 'app/entities/assistantWithVideo/video/video.reducer';
import { createEntity, getEntity, reset, updateEntity } from './video-qa.reducer';

export const VideoQAUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const videos = useAppSelector(state => state.assistantwithvideo.video.entities);
  const videoQAEntity = useAppSelector(state => state.assistantwithvideo.videoQA.entity);
  const loading = useAppSelector(state => state.assistantwithvideo.videoQA.loading);
  const updating = useAppSelector(state => state.assistantwithvideo.videoQA.updating);
  const updateSuccess = useAppSelector(state => state.assistantwithvideo.videoQA.updateSuccess);

  const handleClose = () => {
    navigate(`/assistantwithvideo/video-qa${location.search}`);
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
      ...videoQAEntity,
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
          ...videoQAEntity,
          video: videoQAEntity?.video?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="assistantWithVideoApp.assistantWithVideoVideoQa.home.createOrEditLabel" data-cy="VideoQACreateUpdateHeading">
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoVideoQa.home.createOrEditLabel">
              Create or edit a VideoQA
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
                  id="video-qa-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              ) : null}
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoVideoQa.userQuestion')}
                id="video-qa-userQuestion"
                name="userQuestion"
                data-cy="userQuestion"
                type="textarea"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoVideoQa.aiAnswer')}
                id="video-qa-aiAnswer"
                name="aiAnswer"
                data-cy="aiAnswer"
                type="textarea"
              />
              <ValidatedField
                id="video-qa-video"
                name="video"
                data-cy="video"
                label={translate('assistantWithVideoApp.assistantWithVideoVideoQa.video')}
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
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/assistantwithvideo/video-qa" replace color="info">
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

export default VideoQAUpdate;
