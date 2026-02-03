import { IVideo } from 'app/shared/model/assistantWithVideo/video.model';

export interface ISubtitle {
  id?: number;
  content?: string;
  video?: IVideo;
}

export const defaultValue: Readonly<ISubtitle> = {};
