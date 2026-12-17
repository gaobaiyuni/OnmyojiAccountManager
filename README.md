# 阴阳师多账号管家（Android 源码初版）

这是可上传到 GitHub 仓库的 Android Studio 项目源码，包含五个页面：
- 总览
- 账号管理
- 资源管理
- 碎片管理（仅 SP / SSR）
- 跨账号碎片汇总

## 当前版本说明
- 资源类型固定为勾玉、寄售券、体力。
- 寄售券固定登记 1000 张，每角色每自然周最多登记一次。
- 寄售券周次由手机本地日期计算。
- 角色、资源、碎片数据写入应用本地 SharedPreferences。
- 角色删除时同步清理其资源和碎片记录。
- 示例数据为首次启动演示数据。

## 上传到 GitHub
1. 下载并解压 ZIP。
2. 将解压后的**项目里面所有内容**上传到仓库根目录（确保 `settings.gradle.kts` 在仓库根目录，不要多套一层文件夹）。
3. 等待 GitHub Actions 的 `Build Android APK` 工作流运行完成。
4. 打开仓库的 Actions，进入成功的构建任务，在 Artifacts 区域下载 `OnmyojiAccountManager-debug-apk`。
5. 解压 Artifact，得到 `app-debug.apk`，再用安卓手机安装。

也可以用 Android Studio 打开项目，执行 `gradle assembleDebug`。

## 重要限制
这是功能初版源码，尚未在本次环境完成 Android 编译和真机验证。GitHub Actions 首次构建若报错，请把错误截图发回来，我可以继续修复。它不是已经生成的 APK。
