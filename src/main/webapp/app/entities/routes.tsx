import React from 'react';
import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import { ReducersMapObject, combineReducers } from '@reduxjs/toolkit';

import getStore from 'app/config/store';

import entitiesReducers from './reducers';

import Video from './assistantWithVideo/video';
import VideoQA from './assistantWithVideo/video-qa';
import Subtitle from './assistantWithVideo/subtitle';
import FileNode from './assistantWithVideo/file-node';
import Lecture from './assistantWithVideo/lecture';
/* jhipster-needle-add-route-import - JHipster will add routes here */

export default () => {
  const store = getStore();
  store.injectReducer('assistantwithvideo', combineReducers(entitiesReducers as ReducersMapObject));
  return (
    <div>
      <ErrorBoundaryRoutes>
        {/* prettier-ignore */}
        <Route path="/video/*" element={<Video />} />
        <Route path="/video-qa/*" element={<VideoQA />} />
        <Route path="/subtitle/*" element={<Subtitle />} />
        <Route path="/file-node/*" element={<FileNode />} />
        <Route path="/lecture/*" element={<Lecture />} />
        {/* jhipster-needle-add-route-path - JHipster will add routes here */}
      </ErrorBoundaryRoutes>
    </div>
  );
};
