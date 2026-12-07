#!/data/data/com.termux/files/usr/bin/bash
# 在手机 proot 里跑：把工程推到 GitHub（B 方案）
# 用法：先改下面 3 个变量，再 bash push.sh
set -e

GITHUB_USER="你的用户名"
REPO="wechat-xpos"
TOKEN="ghp_你的token"          # Settings → Developer settings → Personal access tokens (classic)，只勾 repo
TAG="v0.1.0"                  # 出 Release 用；想改版本就改这里

cd "$(dirname "$0")"

git init -q 2>/dev/null || true
git add -A
git -c user.name="$GITHUB_USER" -c user.email="$GITHUB_USER@users.noreply.github.com" \
    commit -q -m "wxmod: libxposed API 102 skeleton" || echo "（没有新改动，跳过 commit）"

git branch -M main
git remote remove origin 2>/dev/null || true
git remote add origin "https://$GITHUB_USER:$TOKEN@github.com/$GITHUB_USER/$REPO.git"
git push -u origin main
git tag -f "$TAG"
git push -f origin "$TAG"

echo
echo "已推送。等 3~6 分钟看 Actions："
echo "  https://github.com/$GITHUB_USER/$REPO/actions"
echo "Release 页（APK 在这里，外网可直接下）："
echo "  https://github.com/$GITHUB_USER/$REPO/releases/tag/$TAG"
