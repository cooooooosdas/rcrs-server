# 第二周 Git 学习笔记

## 核心概念
- **工作区 (Working Directory)**：当前正在编辑的目录。
- **暂存区 (Staging Area)**：存放将要被提交的文件改动信息。
- **本地仓库 (Local Repository)**：本地保存的版本库。
- **远程仓库 (Remote Repository)**：像 GitHub 这样托管代码的服务器。

## 核心命令及含义
- `git clone <url>`：将远程仓库克隆到本地。
- `git add <file>`：将工作区的修改添加到暂存区。
- `git commit -m "消息"`：将暂存区的修改提交到本地仓库。
- `git push`：将本地仓库的提交推送到远程仓库。
- `git pull`：拉取远程仓库的最新改动并合并到本地。
- `git branch`：查看、创建或删除分支。
- `git checkout <branch>`：切换到指定分支。
- `git merge <branch>`：将指定分支合并到当前分支。
- `git status`：查看工作区和暂存区的状态。
- `git log`：查看提交历史记录。
- `git diff`：查看文件的具体修改内容。

## 其他知识点
- `.gitignore`：用于指定不需要被 Git 追踪管理的文件或目录（如编译产物、敏感配置等）。
- GitHub Issues：用于追踪任务、Bug 和功能需求。
- Pull Request (PR)：用于向主仓库提交自己的代码修改请求，是团队协作的核心流程。过