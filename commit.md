# 改动记录

## 2026-12-29 新增项目协作约定与校验测试
- 改动位置：
  - `AGENTS.md`（新增）：约定每次改动后 commit 并记录到 `commit.md`；每次改动后编写或更新测试，全量通过后才汇报完成。
  - `commit.md`（新增）：用于追加记录每次改动的位置与说明。
  - `src/test/java/com/example/aiim/AgentConventionsTest.java`（新增）：校验 `AGENTS.md` 包含两条规则、`commit.md` 已记录本次改动。
- 改动说明：落实两条 AI 协作流程要求，并以测试固化约定文件，防止后续遗漏。
- 验证结果：`mvn test` 全量通过（6/6）。
