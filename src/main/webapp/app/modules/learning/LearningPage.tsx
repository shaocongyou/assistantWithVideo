import './LearningPage.scss';

import React, { useEffect, useRef, useState } from 'react';
import { HiChevronLeft, HiChevronRight } from 'react-icons/hi2';
import FileTree from './components/FileTree/FileTree';
import LecturePanel from './components/LecturePanel/LecturePanel';
import QAPanel from './components/QAPanel/QAPanel';
import { generateLecture } from './api/learningApi';

const QA_PANEL_DEFAULT_WIDTH = 340;
const QA_PANEL_MIN_WIDTH = 280;
const QA_PANEL_MAX_WIDTH = 560;
const FILE_TREE_DEFAULT_WIDTH = 280;
const FILE_TREE_MIN_WIDTH = 220;
const FILE_TREE_MAX_WIDTH = 520;

export const LearningPage = () => {
  const [selectedVideoId, setSelectedVideoId] = useState<number | null>(null);
  const [isQAPanelVisible, setIsQAPanelVisible] = useState(true);
  const [isFileTreeVisible, setIsFileTreeVisible] = useState(true);
  const [lectureRefreshKey, setLectureRefreshKey] = useState(0);
  const [isUpdatingLecture, setIsUpdatingLecture] = useState(false);
  const [qaPanelWidth, setQAPanelWidth] = useState(QA_PANEL_DEFAULT_WIDTH);
  const [isResizingQAPanel, setIsResizingQAPanel] = useState(false);
  const [fileTreeWidth, setFileTreeWidth] = useState(FILE_TREE_DEFAULT_WIDTH);
  const [isResizingFileTree, setIsResizingFileTree] = useState(false);
  const qaResizeStateRef = useRef({ startX: 0, startWidth: QA_PANEL_DEFAULT_WIDTH });
  const fileTreeResizeStateRef = useRef({ startX: 0, startWidth: FILE_TREE_DEFAULT_WIDTH });

  const handleVideoSelect = (videoId: number) => {
    setSelectedVideoId(videoId);
  };

  const handleLectureUpdate = () => {
    // 讲稿更新后的回调
  };

  const handleUpdateLecture = async (prompt: string) => {
    if (!selectedVideoId || isUpdatingLecture) return;
    setIsUpdatingLecture(true);
    try {
      await generateLecture(selectedVideoId, prompt);
      setLectureRefreshKey(prev => prev + 1);
    } catch (err) {
      console.error('Failed to update lecture:', err);
    } finally {
      setIsUpdatingLecture(false);
    }
  };

  const toggleQAPanel = () => {
    setIsQAPanelVisible(!isQAPanelVisible);
  };

  const toggleFileTree = () => {
    setIsFileTreeVisible(!isFileTreeVisible);
  };

  const handleQAPanelResizeStart = (e: React.MouseEvent<HTMLDivElement>) => {
    if (!isQAPanelVisible) return;
    e.preventDefault();
    qaResizeStateRef.current = {
      startX: e.clientX,
      startWidth: qaPanelWidth,
    };
    setIsResizingQAPanel(true);
  };

  const handleFileTreeResizeStart = (e: React.MouseEvent<HTMLDivElement>) => {
    if (!isFileTreeVisible) return;
    e.preventDefault();
    fileTreeResizeStateRef.current = {
      startX: e.clientX,
      startWidth: fileTreeWidth,
    };
    setIsResizingFileTree(true);
  };

  const getFileTreeMaxWidth = () => {
    const reservedForQA = isQAPanelVisible ? qaPanelWidth : 0;
    return Math.max(FILE_TREE_MIN_WIDTH, Math.min(FILE_TREE_MAX_WIDTH, window.innerWidth - reservedForQA - 420));
  };

  useEffect(() => {
    if (!isResizingQAPanel) return;

    const handleMouseMove = (e: MouseEvent) => {
      const delta = qaResizeStateRef.current.startX - e.clientX;
      const nextWidth = Math.max(QA_PANEL_MIN_WIDTH, Math.min(QA_PANEL_MAX_WIDTH, qaResizeStateRef.current.startWidth + delta));
      setQAPanelWidth(nextWidth);
    };

    const handleMouseUp = () => {
      setIsResizingQAPanel(false);
    };

    window.addEventListener('mousemove', handleMouseMove);
    window.addEventListener('mouseup', handleMouseUp);
    document.body.style.cursor = 'col-resize';
    document.body.style.userSelect = 'none';

    return () => {
      window.removeEventListener('mousemove', handleMouseMove);
      window.removeEventListener('mouseup', handleMouseUp);
      document.body.style.cursor = '';
      document.body.style.userSelect = '';
    };
  }, [isResizingQAPanel]);

  useEffect(() => {
    if (!isResizingFileTree) return;

    const handleMouseMove = (e: MouseEvent) => {
      const delta = e.clientX - fileTreeResizeStateRef.current.startX;
      const maxWidth = getFileTreeMaxWidth();
      const nextWidth = Math.max(FILE_TREE_MIN_WIDTH, Math.min(maxWidth, fileTreeResizeStateRef.current.startWidth + delta));
      setFileTreeWidth(nextWidth);
    };

    const handleMouseUp = () => {
      setIsResizingFileTree(false);
    };

    window.addEventListener('mousemove', handleMouseMove);
    window.addEventListener('mouseup', handleMouseUp);
    document.body.style.cursor = 'col-resize';
    document.body.style.userSelect = 'none';

    return () => {
      window.removeEventListener('mousemove', handleMouseMove);
      window.removeEventListener('mouseup', handleMouseUp);
      document.body.style.cursor = '';
      document.body.style.userSelect = '';
    };
  }, [isResizingFileTree, isQAPanelVisible, qaPanelWidth]);

  useEffect(() => {
    const handleWindowResize = () => {
      setFileTreeWidth(prev => Math.min(prev, getFileTreeMaxWidth()));
    };
    window.addEventListener('resize', handleWindowResize);
    return () => window.removeEventListener('resize', handleWindowResize);
  }, [isQAPanelVisible, qaPanelWidth]);

  return (
    <div className="learning-page">
      {isFileTreeVisible && (
        <div className="learning-page__file-tree" style={{ width: `${fileTreeWidth}px` }}>
          <FileTree onVideoSelect={handleVideoSelect} onRegenerateEmptyLecturesTriggered={() => setLectureRefreshKey(prev => prev + 1)} />
        </div>
      )}

      {isFileTreeVisible && (
        <div
          className={`learning-page__file-tree-resizer ${isResizingFileTree ? 'learning-page__file-tree-resizer--active' : ''}`}
          style={{ left: `${fileTreeWidth - 4}px` }}
          onMouseDown={handleFileTreeResizeStart}
          title="拖拽调整目录宽度"
        />
      )}

      <button
        className={`learning-page__file-tree-toggle ${!isFileTreeVisible ? 'learning-page__file-tree-toggle--collapsed' : ''}`}
        onClick={toggleFileTree}
        title={isFileTreeVisible ? '收起文件树' : '展开文件树'}
        style={isFileTreeVisible ? { left: `${fileTreeWidth}px` } : undefined}
      >
        {isFileTreeVisible ? <HiChevronLeft size={16} /> : <HiChevronRight size={16} />}
      </button>

      <div className="learning-page__lecture-panel">
        <LecturePanel key={lectureRefreshKey} videoId={selectedVideoId} onLectureUpdate={handleLectureUpdate} />
      </div>

      {isQAPanelVisible && (
        <div
          className={`learning-page__qa-resizer ${isResizingQAPanel ? 'learning-page__qa-resizer--active' : ''}`}
          style={{ right: `${qaPanelWidth - 4}px` }}
          onMouseDown={handleQAPanelResizeStart}
          title="拖拽调整问答面板宽度"
        />
      )}

      {isQAPanelVisible && (
        <div className="learning-page__qa-panel" style={{ width: `${qaPanelWidth}px` }}>
          <QAPanel videoId={selectedVideoId} onUpdateLecture={handleUpdateLecture} isUpdatingLecture={isUpdatingLecture} />
        </div>
      )}

      <button
        className={`learning-page__qa-toggle ${!isQAPanelVisible ? 'learning-page__qa-toggle--collapsed' : ''}`}
        onClick={toggleQAPanel}
        title={isQAPanelVisible ? '隐藏问答' : '显示问答'}
        style={isQAPanelVisible ? { right: `${qaPanelWidth}px` } : undefined}
      >
        {isQAPanelVisible ? <HiChevronRight size={16} /> : <HiChevronLeft size={16} />}
      </button>
    </div>
  );
};

export default LearningPage;
