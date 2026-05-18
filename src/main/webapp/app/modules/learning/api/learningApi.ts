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
const LARGE_UPLOAD_TIMEOUT = 30 * 60 * 1000;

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
  imageUrls?: string[];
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

export const askQuestion = async (videoId: number, question: string, imageUrls: string[] = []): Promise<VideoQADTO> => {
  const response = await axios.post<VideoQADTO>(`${API_URL}/video-qas/ask`, {
    videoId,
    userQuestion: question,
    imageUrls,
  });
  return response.data;
};

export const uploadQaImage = async (videoId: number, file: File): Promise<string> => {
  const formData = new FormData();
  formData.append('videoId', String(videoId));
  formData.append('file', file);
  const response = await axios.post<{ imageUrl: string }>(`${API_URL}/video-qas/images/upload`, formData, {
    headers: {
      'Content-Type': 'multipart/form-data',
    },
  });
  return response.data.imageUrl;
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
    // 覆盖全局 60s 超时，避免大文件上传中途被前端主动断开
    timeout: LARGE_UPLOAD_TIMEOUT,
    onUploadProgress(progressEvent) {
      if (onProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total);
        onProgress(percent);
      }
    },
  });
  return response.data;
};

/**
 * 补传视频文件到已有视频记录，并重新提取字幕/生成讲稿
 * 不会新增 video，只更新指定 videoId 的文件内容
 */
export const reuploadVideoForSubtitle = async (videoId: number, file: File): Promise<VideoDTO> => {
  const formData = new FormData();
  formData.append('file', file);
  const response = await axios.post<VideoDTO>(`${API_URL}/videos/${videoId}/reupload`, formData, {
    headers: {
      'Content-Type': 'multipart/form-data',
    },
    // 补传视频可能很大，禁用短超时导致的连接中断
    timeout: LARGE_UPLOAD_TIMEOUT,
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

export type DirectoryOptimizeAction = 'CREATE_FOLDER' | 'MOVE' | 'RENAME';

export interface DirectoryOptimizeOperation {
  action: DirectoryOptimizeAction;
  nodeId?: number;
  refId?: string;
  name?: string;
  targetParentId?: number | null;
  targetParentRef?: string;
  reason?: string;
}

export interface DirectoryOptimizePlanResponse {
  summary: string;
  operations: DirectoryOptimizeOperation[];
}

export interface DirectoryOptimizeApplyResultItem {
  action: string;
  nodeId?: number;
  success: boolean;
  message?: string;
  createdNodeId?: number;
}

export interface DirectoryOptimizeApplyResponse {
  successCount: number;
  failedCount: number;
  results: DirectoryOptimizeApplyResultItem[];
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

/**
 * AI 生成目录优化方案
 */
export const generateDirectoryOptimizePlan = async (goal?: string): Promise<DirectoryOptimizePlanResponse> => {
  const response = await axios.post<DirectoryOptimizePlanResponse>(`${API_URL}/file-nodes/ai-optimize/plan`, {
    goal,
  });
  return response.data;
};

/**
 * 应用目录优化方案
 */
export const applyDirectoryOptimizePlan = async (operations: DirectoryOptimizeOperation[]): Promise<DirectoryOptimizeApplyResponse> => {
  const response = await axios.post<DirectoryOptimizeApplyResponse>(`${API_URL}/file-nodes/ai-optimize/apply`, {
    operations,
  });
  return response.data;
};

// ==================== 视频处理 API ====================

/**
 * 重试处理失败的视频
 * 根据失败状态决定从哪一步重试
 */
export const retryVideoProcess = async (videoId: number): Promise<VideoDTO> => {
  const response = await axios.post<VideoDTO>(`${API_URL}/videos/${videoId}/retry-process`);
  return response.data;
};

/**
 * 重新生成单个视频讲稿
 */
export const regenerateLectureForVideo = async (videoId: number): Promise<VideoDTO> => {
  const response = await axios.post<VideoDTO>(`${API_URL}/videos/${videoId}/regenerate-lecture`);
  return response.data;
};

export interface RegenerateEmptyLecturesResponse {
  totalVideos: number;
  triggered: number;
  appliedConcurrency: number;
  skippedHasLecture: number;
  skippedNoSubtitle: number;
  skippedInProgress: number;
  skippedStatusUnselected: number;
  skippedMissingVideo: number;
  skippedFailedTrigger: number;
  triggeredVideoIds: number[];
  skippedNoSubtitleVideos: NoSubtitleVideoInfo[];
}

export interface NoSubtitleVideoInfo {
  videoId: number;
  title?: string;
  fileName?: string;
  status?: string;
}

export interface RegenerateEmptyLecturesRequest {
  targetStatuses?: VideoProcessStatus[];
  maxConcurrency?: number;
}

/**
 * 批量重生成当前用户目录中的空讲稿
 */
export const regenerateEmptyLectures = async (request?: RegenerateEmptyLecturesRequest): Promise<RegenerateEmptyLecturesResponse> => {
  const response = await axios.post<RegenerateEmptyLecturesResponse>(`${API_URL}/videos/regenerate-empty-lectures`, request ?? {});
  return response.data;
};

/**
 * 视频处理状态
 */
export type VideoProcessStatus =
  | 'PROCESSING' // 处理中（提取字幕）
  | 'SUBTITLED' // 字幕已提取
  | 'GENERATING_LECTURE' // 生成讲解中
  | 'COMPLETED' // 处理完成
  | 'SUBTITLE_FAILED' // 字幕提取失败
  | 'LECTURE_FAILED' // 讲解生成失败
  | 'NEED_REUPLOAD'; // 需要重新上传

/**
 * 获取状态显示信息
 */
export const getStatusDisplay = (
  status: string | undefined,
): { text: string; color: 'blue' | 'green' | 'red' | 'gray'; canRetry: boolean } => {
  switch (status) {
    case 'PROCESSING':
      return { text: '提取字幕中...', color: 'blue', canRetry: false };
    case 'SUBTITLED':
      return { text: '字幕已提取', color: 'blue', canRetry: false };
    case 'GENERATING_LECTURE':
      return { text: '生成讲解中...', color: 'blue', canRetry: false };
    case 'COMPLETED':
      return { text: '已完成', color: 'green', canRetry: false };
    case 'SUBTITLE_FAILED':
      return { text: '字幕提取失败', color: 'red', canRetry: true };
    case 'LECTURE_FAILED':
      return { text: '讲解生成失败', color: 'red', canRetry: true };
    case 'NEED_REUPLOAD':
      return { text: '需要重新上传', color: 'red', canRetry: false };
    default:
      return { text: '未知状态', color: 'gray', canRetry: false };
  }
};
