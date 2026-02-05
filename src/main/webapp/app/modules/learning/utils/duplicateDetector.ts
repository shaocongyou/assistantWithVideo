/**
 * 重复文件检测工具
 * 检测待上传文件与现有文件的重复情况
 */

import { ScannedFile } from './folderScanner';
import { FileNodeTreeDTO } from '../api/learningApi';

// ==================== 类型定义 ====================

export interface DuplicateInfo {
  fileName: string;
  scannedFile: ScannedFile;
  existingNodeId: number;
  existingPath: string;
  confidence: number; // 0-1，1 表示完全匹配
  reason: string;
}

export interface DuplicateAnalysis {
  duplicates: DuplicateInfo[];
  uniqueFiles: ScannedFile[];
  totalFiles: number;
  duplicateCount: number;
}

// ==================== 检测函数 ====================

/**
 * 检测重复文件
 * @param scannedFiles 扫描到的文件列表
 * @param existingTree 现有文件树
 * @returns 重复分析结果
 */
export function detectDuplicates(scannedFiles: ScannedFile[], existingTree: FileNodeTreeDTO[]): DuplicateAnalysis {
  const existingFiles = flattenFileTree(existingTree);
  const duplicates: DuplicateInfo[] = [];
  const uniqueFiles: ScannedFile[] = [];

  for (const scannedFile of scannedFiles) {
    const duplicate = findDuplicate(scannedFile, existingFiles);

    if (duplicate) {
      duplicates.push(duplicate);
    } else {
      uniqueFiles.push(scannedFile);
    }
  }

  return {
    duplicates,
    uniqueFiles,
    totalFiles: scannedFiles.length,
    duplicateCount: duplicates.length,
  };
}

/**
 * 查找单个文件的重复项
 */
function findDuplicate(scannedFile: ScannedFile, existingFiles: { name: string; id: number; path: string }[]): DuplicateInfo | null {
  const scannedName = scannedFile.name.toLowerCase();
  const scannedNameWithoutExt = removeExtension(scannedName);

  for (const existing of existingFiles) {
    const existingName = existing.name.toLowerCase();
    const existingNameWithoutExt = removeExtension(existingName);

    // 完全匹配文件名
    if (scannedName === existingName) {
      return {
        fileName: scannedFile.name,
        scannedFile,
        existingNodeId: existing.id,
        existingPath: existing.path,
        confidence: 1.0,
        reason: '文件名完全相同',
      };
    }

    // 去除扩展名后匹配
    if (scannedNameWithoutExt === existingNameWithoutExt) {
      return {
        fileName: scannedFile.name,
        scannedFile,
        existingNodeId: existing.id,
        existingPath: existing.path,
        confidence: 0.9,
        reason: '文件名相同（扩展名不同）',
      };
    }

    // 相似度匹配（简单实现）
    const similarity = calculateSimilarity(scannedNameWithoutExt, existingNameWithoutExt);
    if (similarity > 0.8) {
      return {
        fileName: scannedFile.name,
        scannedFile,
        existingNodeId: existing.id,
        existingPath: existing.path,
        confidence: similarity * 0.8,
        reason: `文件名相似 (${Math.round(similarity * 100)}%)`,
      };
    }
  }

  return null;
}

/**
 * 扁平化文件树，提取所有文件节点
 */
function flattenFileTree(tree: FileNodeTreeDTO[], parentPath: string = ''): { name: string; id: number; path: string }[] {
  const result: { name: string; id: number; path: string }[] = [];

  for (const node of tree) {
    const currentPath = parentPath ? `${parentPath}/${node.name}` : node.name;

    if (node.type === 'FILE') {
      result.push({
        name: node.name,
        id: node.id,
        path: currentPath,
      });
    }

    if (node.children && node.children.length > 0) {
      result.push(...flattenFileTree(node.children, currentPath));
    }
  }

  return result;
}

/**
 * 移除文件扩展名
 */
function removeExtension(fileName: string): string {
  const lastDot = fileName.lastIndexOf('.');
  return lastDot > 0 ? fileName.substring(0, lastDot) : fileName;
}

/**
 * 计算两个字符串的相似度（Levenshtein 距离）
 */
function calculateSimilarity(str1: string, str2: string): number {
  const len1 = str1.length;
  const len2 = str2.length;

  if (len1 === 0) return len2 === 0 ? 1 : 0;
  if (len2 === 0) return 0;

  const matrix: number[][] = [];

  for (let i = 0; i <= len1; i++) {
    matrix[i] = [i];
  }
  for (let j = 0; j <= len2; j++) {
    matrix[0][j] = j;
  }

  for (let i = 1; i <= len1; i++) {
    for (let j = 1; j <= len2; j++) {
      const cost = str1[i - 1] === str2[j - 1] ? 0 : 1;
      matrix[i][j] = Math.min(matrix[i - 1][j] + 1, matrix[i][j - 1] + 1, matrix[i - 1][j - 1] + cost);
    }
  }

  const distance = matrix[len1][len2];
  const maxLen = Math.max(len1, len2);
  return 1 - distance / maxLen;
}

/**
 * 检测待上传文件列表内部的重复
 */
export function detectInternalDuplicates(scannedFiles: ScannedFile[]): Map<string, ScannedFile[]> {
  const nameMap = new Map<string, ScannedFile[]>();

  for (const file of scannedFiles) {
    const name = file.name.toLowerCase();
    if (!nameMap.has(name)) {
      nameMap.set(name, []);
    }
    const arr = nameMap.get(name);
    if (arr) {
      arr.push(file);
    }
  }

  // 只返回有重复的
  const duplicates = new Map<string, ScannedFile[]>();
  for (const [name, files] of nameMap) {
    if (files.length > 1) {
      duplicates.set(name, files);
    }
  }

  return duplicates;
}
