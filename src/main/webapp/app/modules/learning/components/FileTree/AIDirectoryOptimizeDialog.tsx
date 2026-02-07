import './AIDirectoryOptimizeDialog.scss';

import React, { useEffect, useMemo, useState } from 'react';
import { Alert, Button, Input, Modal, ModalBody, ModalFooter, ModalHeader, Table } from 'reactstrap';
import {
  applyDirectoryOptimizePlan,
  DirectoryOptimizeOperation,
  DirectoryOptimizePlanResponse,
  generateDirectoryOptimizePlan,
} from '../../api/learningApi';

interface AIDirectoryOptimizeDialogProps {
  isOpen: boolean;
  onClose: () => void;
  onApplied: () => void;
}

const ACTION_LABEL: Record<string, string> = {
  CREATE_FOLDER: '新建文件夹',
  MOVE: '移动节点',
  RENAME: '重命名',
};

export const AIDirectoryOptimizeDialog: React.FC<AIDirectoryOptimizeDialogProps> = ({ isOpen, onClose, onApplied }) => {
  const [goal, setGoal] = useState('');
  const [plan, setPlan] = useState<DirectoryOptimizePlanResponse | null>(null);
  const [isGenerating, setIsGenerating] = useState(false);
  const [isApplying, setIsApplying] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const operationCount = useMemo(() => plan?.operations?.length || 0, [plan]);

  const resetDialogState = () => {
    setGoal('');
    setPlan(null);
    setError(null);
  };

  useEffect(() => {
    if (isOpen) {
      setGoal('');
      setPlan(null);
      setError(null);
    }
  }, [isOpen]);

  const handleClose = () => {
    if (isGenerating || isApplying) return;
    resetDialogState();
    onClose();
  };

  const handleGeneratePlan = async () => {
    setError(null);
    setPlan(null);
    setIsGenerating(true);
    try {
      const result = await generateDirectoryOptimizePlan(goal.trim() || undefined);
      setPlan(result);
    } catch (err: any) {
      setError(err?.response?.data?.message || 'AI 生成优化方案失败');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleApplyPlan = async () => {
    if (!plan || !plan.operations || plan.operations.length === 0) return;
    setError(null);
    setIsApplying(true);
    try {
      const result = await applyDirectoryOptimizePlan(plan.operations);
      if (result.failedCount > 0) {
        if (result.successCount > 0) {
          onApplied();
        }
        setError(`已执行 ${result.successCount} 条，失败 ${result.failedCount} 条，可再次生成更稳妥方案`);
      } else {
        onApplied();
        handleClose();
      }
    } catch (err: any) {
      setError(err?.response?.data?.message || '应用优化方案失败');
    } finally {
      setIsApplying(false);
    }
  };

  const renderOperationTarget = (op: DirectoryOptimizeOperation) => {
    const parentText = op.targetParentRef ? `引用目录: ${op.targetParentRef}` : `父目录ID: ${op.targetParentId ?? '根目录'}`;
    if (op.action === 'CREATE_FOLDER') {
      return `名称: ${op.name || '-'} / ${parentText} / 引用标识: ${op.refId || '-'}`;
    }
    if (op.action === 'MOVE') {
      return `节点ID: ${op.nodeId ?? '-'} -> ${parentText}`;
    }
    return `节点ID: ${op.nodeId ?? '-'} -> 新名称: ${op.name || '-'}`;
  };

  return (
    <Modal isOpen={isOpen} toggle={handleClose} className="ai-directory-optimize-dialog" size="lg">
      <ModalHeader toggle={handleClose}>AI 优化用户目录</ModalHeader>
      <ModalBody>
        <div className="ai-directory-optimize-dialog__goal">
          <label htmlFor="directory-opt-goal">优化目标（可选）</label>
          <Input
            id="directory-opt-goal"
            type="textarea"
            rows={3}
            value={goal}
            onChange={e => setGoal(e.target.value)}
            placeholder="例如：按课程主题分组，统一命名风格，减少重复层级"
            disabled={isGenerating || isApplying}
          />
        </div>

        {error && <Alert color="danger">{error}</Alert>}

        {plan && (
          <div className="ai-directory-optimize-dialog__plan">
            <Alert color="info" className="ai-directory-optimize-dialog__summary">
              {plan.summary || '已生成优化建议'}
            </Alert>

            {operationCount > 0 ? (
              <Table size="sm" bordered responsive>
                <thead>
                  <tr>
                    <th style={{ width: 160 }}>操作</th>
                    <th>目标</th>
                    <th>原因</th>
                  </tr>
                </thead>
                <tbody>
                  {plan.operations.map((op, index) => (
                    <tr key={`${op.action}-${op.nodeId || index}-${index}`}>
                      <td>{ACTION_LABEL[op.action] || op.action}</td>
                      <td>{renderOperationTarget(op)}</td>
                      <td>{op.reason || '-'}</td>
                    </tr>
                  ))}
                </tbody>
              </Table>
            ) : (
              <Alert color="secondary">AI 认为当前目录结构已经较合理，无需调整。</Alert>
            )}
          </div>
        )}
      </ModalBody>
      <ModalFooter>
        <Button color="secondary" onClick={handleClose} disabled={isGenerating || isApplying}>
          关闭
        </Button>
        <Button color="primary" outline onClick={handleGeneratePlan} disabled={isGenerating || isApplying}>
          {isGenerating ? '生成中...' : plan ? '重新生成方案' : '生成优化方案'}
        </Button>
        <Button color="success" onClick={handleApplyPlan} disabled={!plan || operationCount === 0 || isGenerating || isApplying}>
          {isApplying ? '应用中...' : `一键应用（${operationCount}）`}
        </Button>
      </ModalFooter>
    </Modal>
  );
};
