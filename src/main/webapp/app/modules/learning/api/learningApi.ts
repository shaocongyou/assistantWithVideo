import axios from 'axios';

// 检测是否在微服务内部运行（直接访问）还是通过 Gateway 代理
const isDirectAccess = (): boolean => {
  const port = window.location.port;
  // 9061 是 assistantWithVideo 的前端端口（直接访问）
  // 9000/9001 是 Gateway 的 BrowserSync 端口（通过 Gateway）
  // 9060 是 Gateway 的 webpack-dev-server 端口
  return port === '9061' || port === '8081';
};

// 动态获取 API 基础路径
const getApiBaseUrl = (): string => {
  if (isDirectAccess()) {
    // 直接访问微服务（开发模式或独立部署）
    return '/api';
  }
  // 通过 Gateway 代理访问（Module Federation 加载时）
  return '/services/assistantwithvideo/api';
};

const API_URL = getApiBaseUrl();

// ==================== 类型定义 ====================

export interface FileNodeTreeDTO {
  id: number;
  name: string;
  type: 'FOLDER' | 'FILE';
  videoId?: number;
  children: FileNodeTreeDTO[];
}

export interface VideoDTO {
  id: number;
  title: string;
  description?: string;
  filePath?: string;
  fileName?: string;
  status?: string;
}

export interface LectureDTO {
  id: number;
  version: number;
  content: string;
  summary?: string;
  sourceType: 'SUBTITLE' | 'QA_UPDATE' | 'MANUAL';
  relatedQaIds?: string;
  createdAt: string;
  isLatest: boolean;
  video: VideoDTO;
}

export interface VideoQADTO {
  id: number;
  userQuestion: string;
  aiAnswer: string;
  video: VideoDTO;
}

export interface AiExplainResponse {
  videoId: number;
  videoTitle: string;
  prompt: string;
  explanation: string;
  lectureId: number;
  lectureVersion: number;
}

// ==================== 文件树 API ====================

export const getFileTree = async (): Promise<FileNodeTreeDTO[]> => {
  const response = await axios.get<FileNodeTreeDTO[]>(`${API_URL}/file-nodes/tree`);
  return response.data;
};

// ==================== 视频 API ====================

export const getVideo = async (videoId: number): Promise<VideoDTO> => {
  const response = await axios.get<VideoDTO>(`${API_URL}/videos/${videoId}`);
  return response.data;
};

// ==================== 讲稿 API ====================

export const getLecturesByVideoId = async (videoId: number): Promise<LectureDTO[]> => {
  const response = await axios.get<LectureDTO[]>(`${API_URL}/lectures`, {
    params: { 'video.id': videoId, page: 0, size: 100 },
  });
  return response.data;
};

export const generateLecture = async (videoId: number, prompt?: string): Promise<AiExplainResponse> => {
  const response = await axios.post<AiExplainResponse>(`${API_URL}/videos/${videoId}/ai-explain`, {
    prompt: prompt || '请帮我讲解这个视频的内容',
  });
  return response.data;
};

// ==================== 问答 API ====================

export const getQAsByVideoId = async (videoId: number): Promise<VideoQADTO[]> => {
  const response = await axios.get<VideoQADTO[]>(`${API_URL}/video-qas`, {
    params: { 'video.id': videoId, page: 0, size: 100 },
  });
  return response.data;
};

export const askQuestion = async (videoId: number, question: string): Promise<VideoQADTO> => {
  const response = await axios.post<VideoQADTO>(`${API_URL}/video-qas/ask`, {
    videoId,
    userQuestion: question,
  });
  return response.data;
};

// ==================== 上传 API ====================

export const uploadVideo = async (
  file: File,
  title: string,
  folderId: number | null,
  onProgress?: (progress: number) => void,
): Promise<VideoDTO> => {
  const formData = new FormData();
  formData.append('file', file);
  formData.append('title', title);
  if (folderId !== null) {
    formData.append('folderId', folderId.toString());
  }

  const response = await axios.post<VideoDTO>(`${API_URL}/videos/upload`, formData, {
    headers: {
      'Content-Type': 'multipart/form-data',
    },
    onUploadProgress(progressEvent) {
      if (onProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total);
        onProgress(percent);
      }
    },
  });
  return response.data;
};

// ==================== 文件夹 API ====================

export const createFolder = async (name: string, parentId: number | null): Promise<FileNodeTreeDTO> => {
  const response = await axios.post<FileNodeTreeDTO>(`${API_URL}/file-nodes/folder`, {
    name,
    parentId,
  });
  return response.data;
};

// ==================== 删除 API ====================

export const deleteFileNode = async (nodeId: number): Promise<void> => {
  await axios.delete(`${API_URL}/file-nodes/${nodeId}/recursive`);
};

// ==================== 批量操作 API ====================

export interface FolderInfo {
  name: string;
  parentId: number | null;
}

export interface BatchCreateFoldersResponse {
  created: FileNodeTreeDTO[];
  existing: FileNodeTreeDTO[];
}

/**
 * 批量创建文件夹
 * 用于文件夹上传时一次性创建目录结构
 */
export const batchCreateFolders = async (folders: FolderInfo[]): Promise<BatchCreateFoldersResponse> => {
  const response = await axios.post<BatchCreateFoldersResponse>(`${API_URL}/file-nodes/batch-folders`, {
    folders,
  });
  return response.data;
};
