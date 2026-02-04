/**
 * 视频文件验证工具
 */

export const SUPPORTED_VIDEO_TYPES = ['video/mp4', 'video/avi', 'video/quicktime', 'video/x-matroska', 'video/webm'];

export const SUPPORTED_EXTENSIONS = ['.mp4', '.avi', '.mov', '.mkv', '.webm'];

export const MAX_FILE_SIZE_WARNING = 500 * 1024 * 1024;

export function validateFileType(file: File): { valid: boolean; message?: string } {
  if (file.type && SUPPORTED_VIDEO_TYPES.includes(file.type)) {
    return { valid: true };
  }

  const fileName = file.name.toLowerCase();
  const hasValidExtension = SUPPORTED_EXTENSIONS.some(ext => fileName.endsWith(ext));

  if (hasValidExtension) {
    return { valid: true };
  }

  return {
    valid: false,
    message: `不支持的文件类型。支持的格式：${SUPPORTED_EXTENSIONS.join(', ')}`,
  };
}

export function validateFileSize(file: File): { needsWarning: boolean; message?: string } {
  if (file.size > MAX_FILE_SIZE_WARNING) {
    const sizeMB = (file.size / 1024 / 1024).toFixed(1);
    return {
      needsWarning: true,
      message: `文件较大 (${sizeMB}MB)，上传可能需要较长时间`,
    };
  }
  return { needsWarning: false };
}

export function formatFileSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  if (bytes < 1024 * 1024 * 1024) return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  return `${(bytes / 1024 / 1024 / 1024).toFixed(1)} GB`;
}
