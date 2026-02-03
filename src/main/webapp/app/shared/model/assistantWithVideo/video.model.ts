export interface IVideo {
  id?: number;
  title?: string;
  description?: string | null;
  filePath?: string | null;
  fileName?: string | null;
  fileSize?: number | null;
  duration?: number | null;
  status?: string | null;
}

export const defaultValue: Readonly<IVideo> = {};
