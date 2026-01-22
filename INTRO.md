# SmallPip 實作簡介

本文件說明 SmallPip 專案的程式碼結構與實作細節。

## 核心類別

### 1. `PipManager.kt` (App 內畫中畫管理器)

負責處理應用程式內部的懸浮視窗邏輯。

*   **View 的轉移**:
    *   `enterPip(view)`: 將目標 View 從原本的父容器 (`ViewGroup`) 移除，並加入到一個新建的懸浮 `FrameLayout` (`pipWindow`) 中。
    *   同時記錄原始的 `originalParent`, `originalViewIndex`, 和 `originalParams`，以便還原。
*   **懸浮視窗 UI**:
    *   動態建立包含「關閉」與「還原」按鈕的控制層。
    *   設定 `DraggableTouchListener` 來處理觸控拖曳事件。
*   **拖曳邏輯 (`DraggableTouchListener`)**:
    *   監聽 `MotionEvent`。
    *   在 `ACTION_MOVE` 時，根據手指移動的距離更新 `FrameLayout.LayoutParams` 的 `leftMargin` 與 `topMargin`。
    *   **中心點移動優化**: 計算邏輯經過調整，確保拖曳時視窗跟隨手指移動更加平滑直覺。
*   **還原與關閉**:
    *   `restorePip()`: 將 View 放回原本的父容器位置。
    *   `closePip()`: 僅移除懸浮視窗，不還原 View（視同關閉）。

### 2. `MainActivity.kt` (主活動與系統 PiP 整合)

負責 UI 初始化與 Android 系統級 PiP 的生命週期管理。

*   **自動進入系統 PiP**:
    *   覆寫 `onUserLeaveHint()`: 當使用者按下 Home 鍵時觸發。
    *   **狀態檢查**: 檢查 `pipManager.isPipShown`。如果 App 內 PiP 正開啟，先呼叫 `restorePip()` 還原，確保 View 準備好被系統 PiP 使用。
    *   **平滑過渡**: 使用 `PictureInPictureParams.Builder().setSourceRectHint(...)` 設定來源矩形，讓系統動畫從目標 View 的位置開始縮小。
*   **PiP 模式變更監聽**:
    *   覆寫 `onPictureInPictureModeChanged()`。
    *   **進入 PiP (`isInPictureInPictureMode = true`)**:
        *   隱藏 `pipButton`。
        *   將 `pipContent` 的寬高設為 `MATCH_PARENT`，使其填滿整個 PiP 視窗。
    *   **離開 PiP (`isInPictureInPictureMode = false`)**:
        *   恢復 `pipButton` 顯示。
        *   將 `pipContent` 的 LayoutParams 還原為原本的大小。

## AndroidManifest.xml 設定

*   `android:supportsPictureInPicture="true"`: 宣告 Activity 支援 PiP。
*   `android:configChanges="..."`: 包含 `screenSize|smallestScreenSize|screenLayout|orientation`，防止在進入/退出 PiP 造成 Activity 重啟，確保流暢體驗。
