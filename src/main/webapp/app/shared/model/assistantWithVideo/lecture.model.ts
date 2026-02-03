import dayjs from 'dayjs';
import { IVideo } from 'app/shared/model/assistantWithVideo/video.model';
import { LectureSourceType } from 'app/shared/model/enumerations/lecture-source-type.model';

export interface ILecture {
  id?: number;
  version?: number;
  content?: string;
  summary?: string | null;
  sourceType?: keyof typeof LectureSourceType | null;
  relatedQaIds?: string | null;
  createdAt?: dayjs.Dayjs;
  isLatest?: boolean | null;
  video?: IVideo;
}

export const defaultValue: Readonly<ILecture> = {
  isLatest: false,
};
