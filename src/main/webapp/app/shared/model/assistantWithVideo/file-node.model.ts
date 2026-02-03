import { IVideo } from 'app/shared/model/assistantWithVideo/video.model';
import { IUser } from 'app/shared/model/user.model';
import { FileNodeType } from 'app/shared/model/enumerations/file-node-type.model';

export interface IFileNode {
  id?: number;
  name?: string;
  type?: keyof typeof FileNodeType;
  parent?: IFileNode | null;
  video?: IVideo | null;
  user?: IUser;
}

export const defaultValue: Readonly<IFileNode> = {};
