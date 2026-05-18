import './BatchRegenerateDialog.scss';

import React, { useEffect, useMemo, useState } from 'react';
import { Button, Input, Label, Modal, ModalBody, ModalFooter, ModalHeader } from 'reactstrap';
import { HiArrowPath, HiBolt, HiExclamationTriangle, HiSparkles } from 'react-icons/hi2';
import { VideoProcessStatus } from '../../api/learningApi';

interface BatchRegenerateDialogProps {
  isOpen: boolean;
  isSubmitting: boolean;
  onClose: () => void;
  onSubmit: (statuses: VideoProcessStatus[], maxConcurrency: number) => Promise<void>;
}

interface StatusOption {
  value: VideoProcessStatus;
  title: string;
  description: string;
  tone: 'processing' | 'failed' | 'ready';
}

const STATUS_OPTIONS: StatusOption[] = [
  {
    value: 'GENERATING_LECTURE',
    title: '讲稿生成中',
    description: '用于讲稿长时间卡住时，重新触发生成队列',
    tone: 'processing',
  },
  {
    value: 'PROCESSING',
    title: '字幕提取中',
    description: '仅当状态异常卡住时建议勾选，系统会先检查字幕可用性',
    tone: 'processing',
  },
  {
    value: 'LECTURE_FAILED',
    title: '讲稿生成失败',
    description: '优先重试这类视频，通常最容易恢复',
    tone: 'failed',
  },
  {
    value: 'SUBTITLE_FAILED',
    title: '字幕提取失败',
    description: '会尝试重走后续流程；若字幕缺失会自动跳过',
    tone: 'failed',
  },
  {
    value: 'SUBTITLED',
    title: '字幕已提取',
    description: '已有字幕但讲稿为空，适合批量补全讲稿',
    tone: 'ready',
  },
  {
    value: 'COMPLETED',
    title: '已完成（讲稿为空）',
    description: '状态已完成但内容缺失时，补触发讲稿生成',
    tone: 'ready',
  },
];

const DEFAULT_SELECTED: VideoProcessStatus[] = ['LECTURE_FAILED', 'SUBTITLE_FAILED', 'SUBTITLED', 'COMPLETED'];
const DEFAULT_MAX_CONCURRENCY = 4;
const MIN_MAX_CONCURRENCY = 1;
const MAX_MAX_CONCURRENCY = 12;

const TONE_LABEL: Record<StatusOption['tone'], string> = {
  processing: '处理中',
  failed: '失败',
  ready: '可补全',
};

export const BatchRegenerateDialog: React.FC<BatchRegenerateDialogProps> = ({ isOpen, isSubmitting, onClose, onSubmit }) => {
  const [selected, setSelected] = useState<VideoProcessStatus[]>(DEFAULT_SELECTED);
  const [maxConcurrency, setMaxConcurrency] = useState<number>(DEFAULT_MAX_CONCURRENCY);

  useEffect(() => {
    if (isOpen) {
      setSelected(DEFAULT_SELECTED);
      setMaxConcurrency(DEFAULT_MAX_CONCURRENCY);
    }
  }, [isOpen]);

  const selectedSet = useMemo(() => new Set(selected), [selected]);

  const toggleStatus = (status: VideoProcessStatus) => {
    setSelected(prev => (prev.includes(status) ? prev.filter(item => item !== status) : [...prev, status]));
  };

  const handleSelectAll = () => {
    setSelected(STATUS_OPTIONS.map(option => option.value));
  };

  const handleClear = () => {
    setSelected([]);
  };

  const handleSubmit = async () => {
    if (selected.length === 0 || isSubmitting) return;
    await onSubmit(selected, maxConcurrency);
  };

  const handleConcurrencyChange = (value: number) => {
    if (!Number.isFinite(value)) return;
    const normalized = Math.max(MIN_MAX_CONCURRENCY, Math.min(MAX_MAX_CONCURRENCY, Math.floor(value)));
    setMaxConcurrency(normalized);
  };

  const handleClose = () => {
    if (isSubmitting) return;
    onClose();
  };

  return (
    <Modal isOpen={isOpen} toggle={handleClose} className="batch-regenerate-dialog" size="lg">
      <ModalHeader toggle={handleClose}>
        <span className="batch-regenerate-dialog__title">
          <HiArrowPath size={18} />
          批量重生成类型
        </span>
      </ModalHeader>
      <ModalBody>
        <div className="batch-regenerate-dialog__intro">
          <HiSparkles size={16} />
          选择要处理的视频状态，系统会在“讲稿为空”前提下触发重生成。
        </div>

        <div className="batch-regenerate-dialog__toolbar">
          <Button color="link" size="sm" onClick={handleSelectAll} disabled={isSubmitting}>
            全选
          </Button>
          <Button color="link" size="sm" onClick={handleClear} disabled={isSubmitting}>
            清空
          </Button>
          <span className="batch-regenerate-dialog__count">已选 {selected.length} 项</span>
        </div>

        <div className="batch-regenerate-dialog__concurrency">
          <div className="batch-regenerate-dialog__concurrency-header">
            <span>并发数</span>
            <strong>{maxConcurrency}</strong>
          </div>
          <div className="batch-regenerate-dialog__concurrency-controls">
            <Input
              type="range"
              min={MIN_MAX_CONCURRENCY}
              max={MAX_MAX_CONCURRENCY}
              step={1}
              value={maxConcurrency}
              onChange={e => handleConcurrencyChange(Number(e.target.value))}
              disabled={isSubmitting}
            />
            <Input
              type="number"
              min={MIN_MAX_CONCURRENCY}
              max={MAX_MAX_CONCURRENCY}
              step={1}
              value={maxConcurrency}
              onChange={e => handleConcurrencyChange(Number(e.target.value))}
              disabled={isSubmitting}
            />
          </div>
          <p>建议 4-8。并发越高速度越快，但越容易触发外部 API 限流。</p>
        </div>

        <div className="batch-regenerate-dialog__options">
          {STATUS_OPTIONS.map(option => {
            const checked = selectedSet.has(option.value);
            return (
              <Label
                key={option.value}
                className={`batch-regenerate-dialog__option batch-regenerate-dialog__option--${option.tone} ${
                  checked ? 'batch-regenerate-dialog__option--selected' : ''
                }`}
              >
                <Input
                  type="checkbox"
                  checked={checked}
                  onChange={() => toggleStatus(option.value)}
                  disabled={isSubmitting}
                  className="batch-regenerate-dialog__checkbox"
                />
                <div className="batch-regenerate-dialog__option-main">
                  <div className="batch-regenerate-dialog__option-header">
                    <span>{option.title}</span>
                    <span className="batch-regenerate-dialog__badge">
                      {option.tone === 'failed' && <HiExclamationTriangle size={12} />}
                      {option.tone === 'processing' && <HiBolt size={12} />}
                      {option.tone === 'ready' && <HiSparkles size={12} />}
                      {TONE_LABEL[option.tone]}
                    </span>
                  </div>
                  <p>{option.description}</p>
                </div>
              </Label>
            );
          })}
        </div>
      </ModalBody>
      <ModalFooter>
        <Button color="secondary" onClick={handleClose} disabled={isSubmitting}>
          取消
        </Button>
        <Button color="primary" onClick={handleSubmit} disabled={selected.length === 0 || isSubmitting}>
          {isSubmitting ? '处理中...' : `开始重生成（${selected.length}）`}
        </Button>
      </ModalFooter>
    </Modal>
  );
};
