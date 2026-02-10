import { IVideo } from 'app/shared/model/assistantWithVideo/video.model';

export interface IVideoQA {
  id?: number;
  userQuestion?: string;
  aiAnswer?: string | null;
  imageUrls?: string[] | null;
  video?: IVideo;
}

export const defaultValue: Readonly<IVideoQA> = {};
