import React, { useEffect } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, FormText, Row, UncontrolledTooltip } from 'reactstrap';
import { Translate, ValidatedField, ValidatedForm, translate } from 'react-jhipster';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';

import { getEntities as getFileNodes } from 'app/entities/assistantWithVideo/file-node/file-node.reducer';
import { getEntities as getVideos } from 'app/entities/assistantWithVideo/video/video.reducer';
import { getUsers } from 'app/shared/reducers/user-management';
import { FileNodeType } from 'app/shared/model/enumerations/file-node-type.model';
import { createEntity, getEntity, reset, updateEntity } from './file-node.reducer';

export const FileNodeUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const fileNodes = useAppSelector(state => state.assistantwithvideo.fileNode.entities);
  const videos = useAppSelector(state => state.assistantwithvideo.video.entities);
  const users = useAppSelector(state => state.userManagement.users);
  const fileNodeEntity = useAppSelector(state => state.assistantwithvideo.fileNode.entity);
  const loading = useAppSelector(state => state.assistantwithvideo.fileNode.loading);
  const updating = useAppSelector(state => state.assistantwithvideo.fileNode.updating);
  const updateSuccess = useAppSelector(state => state.assistantwithvideo.fileNode.updateSuccess);
  const fileNodeTypeValues = Object.keys(FileNodeType);

  const handleClose = () => {
    navigate(`/assistantwithvideo/file-node${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getFileNodes({}));
    dispatch(getVideos({}));
    dispatch(getUsers({}));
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
      ...fileNodeEntity,
      ...values,
      parent: fileNodes.find(it => it.id.toString() === values.parent?.toString()),
      video: videos.find(it => it.id.toString() === values.video?.toString()),
      user: users.find(it => it.id.toString() === values.user?.toString()),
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
          type: 'FOLDER',
          ...fileNodeEntity,
          parent: fileNodeEntity?.parent?.id,
          video: fileNodeEntity?.video?.id,
          user: fileNodeEntity?.user?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="assistantWithVideoApp.assistantWithVideoFileNode.home.createOrEditLabel" data-cy="FileNodeCreateUpdateHeading">
            <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.home.createOrEditLabel">
              Create or edit a FileNode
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
                  id="file-node-id"
                  label={translate('global.field.id')}
                  validate={{ required: true }}
                />
              ) : null}
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoFileNode.name')}
                id="file-node-name"
                name="name"
                data-cy="name"
                type="text"
                validate={{
                  required: { value: true, message: translate('entity.validation.required') },
                }}
              />
              <UncontrolledTooltip target="nameLabel">
                <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.help.name" />
              </UncontrolledTooltip>
              <ValidatedField
                label={translate('assistantWithVideoApp.assistantWithVideoFileNode.type')}
                id="file-node-type"
                name="type"
                data-cy="type"
                type="select"
              >
                {fileNodeTypeValues.map(fileNodeType => (
                  <option value={fileNodeType} key={fileNodeType}>
                    {translate(`assistantWithVideoApp.FileNodeType.${fileNodeType}`)}
                  </option>
                ))}
              </ValidatedField>
              <UncontrolledTooltip target="typeLabel">
                <Translate contentKey="assistantWithVideoApp.assistantWithVideoFileNode.help.type" />
              </UncontrolledTooltip>
              <ValidatedField
                id="file-node-parent"
                name="parent"
                data-cy="parent"
                label={translate('assistantWithVideoApp.assistantWithVideoFileNode.parent')}
                type="select"
              >
                <option value="" key="0" />
                {fileNodes
                  ? fileNodes.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <ValidatedField
                id="file-node-video"
                name="video"
                data-cy="video"
                label={translate('assistantWithVideoApp.assistantWithVideoFileNode.video')}
                type="select"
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
              <ValidatedField
                id="file-node-user"
                name="user"
                data-cy="user"
                label={translate('assistantWithVideoApp.assistantWithVideoFileNode.user')}
                type="select"
                required
              >
                <option value="" key="0" />
                {users
                  ? users.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <FormText>
                <Translate contentKey="entity.validation.required">This field is required.</Translate>
              </FormText>
              <Button
                tag={Link}
                id="cancel-save"
                data-cy="entityCreateCancelButton"
                to="/assistantwithvideo/file-node"
                replace
                color="info"
              >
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

export default FileNodeUpdate;
