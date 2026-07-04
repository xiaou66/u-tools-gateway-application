package com.ai.gateway.module.ai.skill.source.dto;

import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillEntryDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillFileSnapshotDO;
import com.ai.gateway.module.ai.skill.source.dal.dataobject.AiSkillSnapshotDO;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Skill 快照构建结果，按条目聚合待持久化的 entry、snapshot 和文件快照。
 */
@Data
public class SkillSnapshotBuildResult {
    /** 构建出的 Skill 条目集合。 */
    private List<EntryBuildResult> entries = new ArrayList<>();

    /**
     * 单个 Skill 条目的快照构建结果。
     */
    @Data
    public static class EntryBuildResult {
        /** 来源条目。 */
        private AiSkillEntryDO entry;
        /** 条目快照。 */
        private AiSkillSnapshotDO snapshot;
        /** 文件快照集合。 */
        private List<AiSkillFileSnapshotDO> files = new ArrayList<>();

        /** 获取条目 key，便于测试和调用方做冲突判断。 */
        public String getEntryKey() {
            return entry.getEntryKey();
        }

        /** 获取条目更新状态。 */
        public String getUpdateStatus() {
            return entry.getUpdateStatus();
        }
    }
}
