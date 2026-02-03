import React, { useEffect } from 'react';
import { Translate } from 'react-jhipster';

import MenuItem from 'app/shared/layout/menus/menu-item';
import { addTranslationSourcePrefix } from 'app/shared/reducers/locale';
import { useAppDispatch, useAppSelector } from 'app/config/store';

const EntitiesMenu = () => {
  const lastChange = useAppSelector(state => state.locale.lastChange);
  const dispatch = useAppDispatch();
  useEffect(() => {
    dispatch(addTranslationSourcePrefix('services/assistantwithvideo/'));
  }, [lastChange]);

  return (
    <>
      {/* prettier-ignore */}
      <MenuItem icon="asterisk" to="/assistantwithvideo/video">
        <Translate contentKey="global.menu.entities.assistantWithVideoVideo" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/assistantwithvideo/video-qa">
        <Translate contentKey="global.menu.entities.assistantWithVideoVideoQa" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/assistantwithvideo/subtitle">
        <Translate contentKey="global.menu.entities.assistantWithVideoSubtitle" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/assistantwithvideo/file-node">
        <Translate contentKey="global.menu.entities.assistantWithVideoFileNode" />
      </MenuItem>
      <MenuItem icon="asterisk" to="/assistantwithvideo/lecture">
        <Translate contentKey="global.menu.entities.assistantWithVideoLecture" />
      </MenuItem>
      {/* jhipster-needle-add-entity-to-menu - JHipster will add entities to the menu here */}
    </>
  );
};

export default EntitiesMenu;
