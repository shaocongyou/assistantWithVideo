import video from 'app/entities/assistantWithVideo/video/video.reducer';
import videoQA from 'app/entities/assistantWithVideo/video-qa/video-qa.reducer';
import subtitle from 'app/entities/assistantWithVideo/subtitle/subtitle.reducer';
import fileNode from 'app/entities/assistantWithVideo/file-node/file-node.reducer';
import lecture from 'app/entities/assistantWithVideo/lecture/lecture.reducer';
/* jhipster-needle-add-reducer-import - JHipster will add reducer here */

const entitiesReducers = {
  video,
  videoQA,
  subtitle,
  fileNode,
  lecture,
  /* jhipster-needle-add-reducer-combine - JHipster will add reducer here */
};

export default entitiesReducers;
