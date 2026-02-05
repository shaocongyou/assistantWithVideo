/**
 * 文件夹扫描工具
 * 递归扫描文件夹内的视频文件，保留目录结构
 */

import { SUPPORTED_VIDEO_TYPES, SUPPORTED_EXTENSIONS } from './fileValidation';

// ==================== 类型定义 ====================

export interface ScannedFile {
  file: File;
  relativePath: string; // 相对于选择的文件夹的路径
  parentFolders: string[]; // 父文件夹路径数组
  name: string;
  size: number;
}

export interface FolderNode {
  name: string;
  path: string;
  children: FolderNode[];
  files: string[]; // 该文件夹下的文件名
}

export interface ScanResult {
  files: ScannedFile[];
  folderStructure: FolderNode[];
  totalSize: number;
  totalCount: number;
  rootFolderName: string;
}

// ==================== 工具函数 ====================

/**
 * 检查文件是否为视频文件
 */
export function isVideoFile(file: File): boolean {
  // 检查 MIME 类型
  if (file.type && SUPPORTED_VIDEO_TYPES.includes(file.type)) {
    return true;
  }

  // 检查扩展名
  const fileName = file.name.toLowerCase();
  return SUPPORTED_EXTENSIONS.some(ext => fileName.endsWith(ext));
}

/**
 * 从 DataTransferItemList 扫描文件夹
 * 用于拖拽上传
 */
export async function scanFromDataTransfer(items: DataTransferItemList): Promise<ScanResult | null> {
  for (let i = 0; i < items.length; i++) {
    const item = items[i];
    const entry = item.webkitGetAsEntry?.();
    if (entry?.isDirectory) {
      return scanFolder(entry as FileSystemDirectoryEntry);
    }
  }
  return null;
}

/**
 * 从 input[type=file] 扫描文件夹
 * 用于点击选择文件夹
 */
export function scanFromFileList(fileList: FileList, rootFolderName: string): ScanResult {
  const files: ScannedFile[] = [];
  let totalSize = 0;

  for (let i = 0; i < fileList.length; i++) {
    const file = fileList[i];

    if (!isVideoFile(file)) {
      continue;
    }

    // webkitRelativePath 格式: "folderName/subFolder/file.mp4"
    const relativePath = (file as any).webkitRelativePath || file.name;
    const pathParts = relativePath.split('/');

    // 移除根文件夹名和文件名，得到中间的文件夹路径
    const parentFolders = pathParts.slice(1, -1);

    files.push({
      file,
      relativePath: pathParts.slice(1).join('/'), // 不包含根文件夹名
      parentFolders,
      name: file.name,
      size: file.size,
    });

    totalSize += file.size;
  }

  const folderStructure = buildFolderStructure(files);

  return {
    files,
    folderStructure,
    totalSize,
    totalCount: files.length,
    rootFolderName,
  };
}

/**
 * 扫描 FileSystemDirectoryEntry（用于拖拽上传）
 */
export async function scanFolder(dirEntry: FileSystemDirectoryEntry): Promise<ScanResult> {
  const files: ScannedFile[] = [];
  let totalSize = 0;

  await scanDirectoryRecursive(dirEntry, '', [], files);

  for (const f of files) {
    totalSize += f.size;
  }

  const folderStructure = buildFolderStructure(files);

  return {
    files,
    folderStructure,
    totalSize,
    totalCount: files.length,
    rootFolderName: dirEntry.name,
  };
}

/**
 * 递归扫描目录
 */
async function scanDirectoryRecursive(
  dirEntry: FileSystemDirectoryEntry,
  currentPath: string,
  parentFolders: string[],
  results: ScannedFile[],
): Promise<void> {
  const entries = await readDirectoryEntries(dirEntry);

  for (const entry of entries) {
    if (entry.isFile) {
      const file = await getFileFromEntry(entry as FileSystemFileEntry);
      if (file && isVideoFile(file)) {
        const relativePath = currentPath ? `${currentPath}/${file.name}` : file.name;
        results.push({
          file,
          relativePath,
          parentFolders: [...parentFolders],
          name: file.name,
          size: file.size,
        });
      }
    } else if (entry.isDirectory) {
      const newPath = currentPath ? `${currentPath}/${entry.name}` : entry.name;
      const newParentFolders = [...parentFolders, entry.name];
      await scanDirectoryRecursive(entry as FileSystemDirectoryEntry, newPath, newParentFolders, results);
    }
  }
}

/**
 * 读取目录条目
 */
function readDirectoryEntries(dirEntry: FileSystemDirectoryEntry): Promise<FileSystemEntry[]> {
  return new Promise((resolve, reject) => {
    const reader = dirEntry.createReader();
    const allEntries: FileSystemEntry[] = [];

    const readBatch = () => {
      reader.readEntries(
        entries => {
          if (entries.length === 0) {
            resolve(allEntries);
          } else {
            allEntries.push(...entries);
            readBatch(); // 继续读取，因为 readEntries 可能分批返回
          }
        },
        error => reject(error),
      );
    };

    readBatch();
  });
}

/**
 * 从 FileSystemFileEntry 获取 File 对象
 */
function getFileFromEntry(fileEntry: FileSystemFileEntry): Promise<File | null> {
  return new Promise(resolve => {
    fileEntry.file(
      file => resolve(file),
      () => resolve(null),
    );
  });
}

/**
 * 根据扫描的文件构建文件夹结构树
 */
export function buildFolderStructure(files: ScannedFile[]): FolderNode[] {
  const root: Map<string, FolderNode> = new Map();

  for (const file of files) {
    let currentLevel = root;
    let currentPath = '';

    for (const folderName of file.parentFolders) {
      currentPath = currentPath ? `${currentPath}/${folderName}` : folderName;

      if (!currentLevel.has(folderName)) {
        const newNode: FolderNode = {
          name: folderName,
          path: currentPath,
          children: [],
          files: [],
        };
        currentLevel.set(folderName, newNode);
      }

      const node = currentLevel.get(folderName);
      if (!node) continue;

      // 如果是最后一个文件夹，添加文件
      if (folderName === file.parentFolders[file.parentFolders.length - 1]) {
        node.files.push(file.name);
      }

      // 转换 children 为 Map 以便继续遍历
      const childMap = new Map<string, FolderNode>();
      for (const child of node.children) {
        childMap.set(child.name, child);
      }
      currentLevel = childMap;

      // 更新 children
      node.children = Array.from(childMap.values());
    }

    // 如果文件在根目录
    if (file.parentFolders.length === 0) {
      // 根目录文件，不需要创建文件夹
    }
  }

  return Array.from(root.values());
}

/**
 * 获取所有需要创建的文件夹路径（扁平化）
 */
export function getAllFolderPaths(files: ScannedFile[]): string[] {
  const paths = new Set<string>();

  for (const file of files) {
    let currentPath = '';
    for (const folder of file.parentFolders) {
      currentPath = currentPath ? `${currentPath}/${folder}` : folder;
      paths.add(currentPath);
    }
  }

  // 按路径深度排序，确保父文件夹先创建
  return Array.from(paths).sort((a, b) => {
    const depthA = a.split('/').length;
    const depthB = b.split('/').length;
    return depthA - depthB;
  });
}
