import React, { useEffect } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, FormText, Row } from 'reactstrap';
import { Translate, ValidatedField, ValidatedForm, isNumber, translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';
import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntities as getVideos } from 'app/entities/assistantWithVideo/video/video.reducer';
import { LectureSourceType } from 'app/shared/model/enumerations/lecture-source-type.model';
import { createEntity, getEntity, reset, updateEntity } from './lecture.reducer';

export const LectureUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const videos = useAppSelector(state => state.assistantwithvideo.video.entities);
  const lectureEntity = useAppSelector(state => state.assistantwithvideo.lecture.entity);
  const loading = useAppSelector(state => state.assistantwithvideo.lecture.loading);
  const updating = useAppSelector(state => state.assistantwithvideo.lecture.updating);
  const updateSuccess = useAppSelector(state => state.assistantwithvideo.lecture.updateSuccess);
  const lectureSourceTypeValues = Object.keys(LectureSourceType);

  const handleClose = () => {
    navigate(`/assistantwithvideo/lecture${location.search}`);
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
    if (values.version !== undefined && typeof values.version !== 'number') {
      values.version = Number(values.version);
    }
    values.createdAt = convertDateTimeToServer(values.createdAt);

    const entity = {
      ...lectureEntity,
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
      ? {
          createdAt: displayDefaultDateTime(),
        }
      : {
          sourceType: 'SUBTITLE',
          ...lectureEntity,
          createdAt: convertDateTimeFromServer(lectureEntity.createdAt),
          video: lectureEntity?.video?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="assistantWithVideoApp.assistantWithVideoLecture.home.createOrEditLabel" data-cy="LectureCreateUpdateHeading">
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoLecture.home.createOrEditLabel">
              Create or edit a Lecture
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
                  id="lecture-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              ) : null}
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoLecture.version')}
                id="lecture-version"
                name="version"
                data-cy="version"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                  validate: v => isNumber(v) || translate('entity.validation.number'),
                }}
              />
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoLecture.content')}
                id="lecture-content"
                name="content"
                data-cy="content"
                type="textarea"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoLecture.summary')}
                id="lecture-summary"
                name="summary"
                data-cy="summary"
                type="text"
              />
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoLecture.sourceType')}
                id="lecture-sourceType"
                name="sourceType"
                data-cy="sourceType"
                type="select"
              >
                {lectureSourceTypeValues.map(lectureSourceType => (
                  <option value={lectureSourceType} key={lectureSourceType}>
                    {translate(`assistantWithVideoApp.LectureSourceType.${lectureSourceType}`)}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoLecture.relatedQaIds')}
                id="lecture-relatedQaIds"
                name="relatedQaIds"
                data-cy="relatedQaIds"
                type="text"
              />
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoLecture.createdAt')}
                id="lecture-createdAt"
                name="createdAt"
                data-cy="createdAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoLecture.isLatest')}
                id="lecture-isLatest"
                name="isLatest"
                data-cy="isLatest"
                check
                type="checkbox"
              />
              <ValidatedField
                id="lecture-video"
                name="video"
                data-cy="video"
                label={translate('assistantWithVideoApp.assistantWithVideoLecture.video')}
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
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/assistantwithvideo/lecture" replace color="info">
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

export default LectureUpdate;
