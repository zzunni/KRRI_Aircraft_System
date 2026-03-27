/*
 * Copyright (c) 2018-2020 DJI
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 *
 */

package dji.v5.ux.sample.showcase.defaultlayout;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import dji.sdk.keyvalue.value.common.CameraLensType;
import dji.sdk.keyvalue.value.common.ComponentIndexType;
import dji.v5.common.callback.CommonCallbacks;
import dji.v5.common.error.IDJIError;
import dji.v5.manager.datacenter.MediaDataCenter;
import dji.v5.manager.datacenter.livestream.LiveStreamSettings;
import dji.v5.manager.datacenter.livestream.LiveStreamStatus;
import dji.v5.manager.datacenter.livestream.LiveStreamStatusListener;
import dji.v5.manager.datacenter.livestream.LiveStreamType;
import dji.v5.manager.datacenter.livestream.settings.RtmpSettings;
import dji.v5.manager.interfaces.ICameraStreamManager;
import dji.v5.manager.interfaces.ILiveStreamManager;
import dji.v5.network.DJINetworkManager;
import dji.v5.network.IDJINetworkStatusListener;
import dji.v5.utils.common.JsonUtil;
import dji.v5.utils.common.LogPath;
import dji.v5.utils.common.LogUtils;
import dji.v5.ux.R;
import dji.v5.ux.accessory.RTKStartServiceHelper;
import dji.v5.ux.cameracore.widget.autoexposurelock.AutoExposureLockWidget;
import dji.v5.ux.cameracore.widget.cameracontrols.CameraControlsWidget;
import dji.v5.ux.cameracore.widget.cameracontrols.lenscontrol.LensControlWidget;
import dji.v5.ux.cameracore.widget.focusexposureswitch.FocusExposureSwitchWidget;
import dji.v5.ux.cameracore.widget.focusmode.FocusModeWidget;
import dji.v5.ux.cameracore.widget.fpvinteraction.FPVInteractionWidget;
import dji.v5.ux.core.base.SchedulerProvider;
import dji.v5.ux.core.communication.BroadcastValues;
import dji.v5.ux.core.communication.GlobalPreferenceKeys;
import dji.v5.ux.core.communication.ObservableInMemoryKeyedStore;
import dji.v5.ux.core.communication.UXKeys;
import dji.v5.ux.core.extension.ViewExtensions;
import dji.v5.ux.core.panel.systemstatus.SystemStatusListPanelWidget;
import dji.v5.ux.core.panel.topbar.TopBarPanelWidget;
import dji.v5.ux.core.util.CameraUtil;
import dji.v5.ux.core.util.DataProcessor;
import dji.v5.ux.core.util.ViewUtil;
import dji.v5.ux.core.widget.fpv.FPVWidget;
import dji.v5.ux.core.widget.hsi.HorizontalSituationIndicatorWidget;
import dji.v5.ux.core.widget.hsi.PrimaryFlightDisplayWidget;
import dji.v5.ux.core.widget.setting.SettingWidget;
import dji.v5.ux.core.widget.simulator.SimulatorIndicatorWidget;
import dji.v5.ux.core.widget.systemstatus.SystemStatusWidget;
import dji.v5.ux.gimbal.GimbalFineTuneWidget;
import dji.v5.ux.map.MapWidget;
import dji.v5.ux.mapkit.core.maps.DJIUiSettings;
import dji.v5.ux.training.simulatorcontrol.SimulatorControlWidget;
import dji.v5.ux.visualcamera.CameraNDVIPanelWidget;
import dji.v5.ux.visualcamera.CameraVisiblePanelWidget;
import dji.v5.ux.visualcamera.zoom.FocalZoomWidget;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;

/**
 * Displays a sample layout of widgets similar to that of the various DJI apps.
 */
public class DefaultLayoutActivity extends AppCompatActivity {

    //region Fields
    private final String TAG = LogUtils.getTag(this);

    protected FPVWidget primaryFpvWidget;
    protected FPVInteractionWidget fpvInteractionWidget;
    protected FPVWidget secondaryFPVWidget;
    protected SystemStatusListPanelWidget systemStatusListPanelWidget;
    protected SimulatorControlWidget simulatorControlWidget;
    protected LensControlWidget lensControlWidget;
    protected AutoExposureLockWidget autoExposureLockWidget;
    protected FocusModeWidget focusModeWidget;
    protected FocusExposureSwitchWidget focusExposureSwitchWidget;
    protected CameraControlsWidget cameraControlsWidget;
    protected HorizontalSituationIndicatorWidget horizontalSituationIndicatorWidget;
    protected PrimaryFlightDisplayWidget pfvFlightDisplayWidget;
    protected CameraNDVIPanelWidget ndviCameraPanel;
    protected CameraVisiblePanelWidget visualCameraPanel;
    protected FocalZoomWidget focalZoomWidget;
    protected SettingWidget settingWidget;
    protected MapWidget mapWidget;
    protected TopBarPanelWidget topBarPanel;
    protected ConstraintLayout fpvParentView;
    private DrawerLayout mDrawerLayout;
    private TextView gimbalAdjustDone;
    private GimbalFineTuneWidget gimbalFineTuneWidget;
    private ComponentIndexType lastDevicePosition = ComponentIndexType.UNKNOWN;
    private CameraLensType lastLensType = CameraLensType.UNKNOWN;


    // RTMP 제어 패널
    private View cardRtmpPanel;
    private Button btnRtmpToggle;
    private EditText etRtmpUrl;
    private Button btnRtmpStart;
    private Button btnRtmpStop;
    private TextView tvRtmpStatus;
    private TextView tvRtmpInfo;
    private ILiveStreamManager liveStreamManager;
    private boolean isRtmpStreaming = false;

    private final LiveStreamStatusListener rtmpStatusListener = new LiveStreamStatusListener() {
        @Override
        public void onLiveStreamStatusUpdate(LiveStreamStatus status) {
            if (status == null) return;
            boolean streaming = status.isStreaming();
            // toString()에 liveVideoFps, liveVideoBitRate, resolution 등 전체 필드 포함 (Kotlin data class)
            // resolution/fps/bitrate 필드는 private이므로 Java에서 toString()으로만 접근
            String statusDump = status.toString();
            LogUtils.d(TAG, "[RTMP] statusUpdate isStreaming=" + streaming + " fullStatus=" + statusDump);
            // bitrate/fps 0 여부: toString()에 "=0" 패턴이 포함되는지로 간접 판단
            boolean looksIdle = statusDump.contains("liveVideoFps=0") || statusDump.contains("liveVideoBitRate=0");
            runOnUiThread(() -> {
                isRtmpStreaming = streaming;
                String infoText = statusDump + "\n--- 진단 ---\nisStreaming=" + streaming;
                if (streaming) {
                    if (looksIdle) {
                        tvRtmpStatus.setText("Status: 연결됨 / 영상 미전송 의심 (fps/bitrate=0)");
                        LogUtils.w(TAG, "[RTMP] isStreaming=true 이지만 fps/bitrate=0 → 영상 프레임 미전송 가능성");
                    } else {
                        tvRtmpStatus.setText("Status: Streaming ✓");
                    }
                    btnRtmpStart.setEnabled(false);
                    btnRtmpStop.setEnabled(true);
                } else {
                    tvRtmpStatus.setText("Status: Idle (isStreaming=false)");
                    btnRtmpStart.setEnabled(true);
                    btnRtmpStop.setEnabled(false);
                }
                tvRtmpInfo.setText(infoText);
            });
        }

        @Override
        public void onError(IDJIError error) {
            String errorCode = error != null ? String.valueOf(error.errorCode()) : "null";
            String errorDesc = error != null ? error.description()               : "null";
            // errorCode로 JNI/초기화 실패 여부 구분 가능
            LogUtils.e(TAG, "[RTMP] onError code=" + errorCode + " desc=" + errorDesc);
            runOnUiThread(() -> {
                isRtmpStreaming = false;
                tvRtmpStatus.setText("Status: Error [" + errorCode + "] " + errorDesc);
                tvRtmpInfo.setText("onError\ncode=" + errorCode + "\n" + errorDesc);
                btnRtmpStart.setEnabled(true);
                btnRtmpStop.setEnabled(false);
            });
        }
    };

    private CompositeDisposable compositeDisposable;
    private final DataProcessor<CameraSource> cameraSourceProcessor = DataProcessor.create(new CameraSource(ComponentIndexType.UNKNOWN,
            CameraLensType.UNKNOWN));
    private final IDJINetworkStatusListener networkStatusListener = isNetworkAvailable -> {
        if (isNetworkAvailable) {
            LogUtils.d(TAG, "isNetworkAvailable=" + true);
            RTKStartServiceHelper.INSTANCE.startRtkService(false);
        }
    };
    private final ICameraStreamManager.AvailableCameraUpdatedListener availableCameraUpdatedListener = new ICameraStreamManager.AvailableCameraUpdatedListener() {
        @Override
        public void onAvailableCameraUpdated(@NonNull List<ComponentIndexType> availableCameraList) {
            runOnUiThread(() -> updateFPVWidgetSource(availableCameraList));
        }

        @Override
        public void onCameraStreamEnableUpdate(@NonNull Map<ComponentIndexType, Boolean> cameraStreamEnableMap) {
            //
        }
    };

    //endregion

    //region Lifecycle
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.uxsdk_activity_default_layout);
        fpvParentView = findViewById(R.id.fpv_holder);
        mDrawerLayout = findViewById(R.id.root_view);
        topBarPanel = findViewById(R.id.panel_top_bar);
        settingWidget = topBarPanel.getSettingWidget();
        primaryFpvWidget = findViewById(R.id.widget_primary_fpv);
        fpvInteractionWidget = findViewById(R.id.widget_fpv_interaction);
        secondaryFPVWidget = findViewById(R.id.widget_secondary_fpv);
        systemStatusListPanelWidget = findViewById(R.id.widget_panel_system_status_list);
        simulatorControlWidget = findViewById(R.id.widget_simulator_control);
        lensControlWidget = findViewById(R.id.widget_lens_control);
        ndviCameraPanel = findViewById(R.id.panel_ndvi_camera);
        visualCameraPanel = findViewById(R.id.panel_visual_camera);
        autoExposureLockWidget = findViewById(R.id.widget_auto_exposure_lock);
        focusModeWidget = findViewById(R.id.widget_focus_mode);
        focusExposureSwitchWidget = findViewById(R.id.widget_focus_exposure_switch);
        pfvFlightDisplayWidget = findViewById(R.id.widget_fpv_flight_display_widget);
        focalZoomWidget = findViewById(R.id.widget_focal_zoom);
        cameraControlsWidget = findViewById(R.id.widget_camera_controls);
        horizontalSituationIndicatorWidget = findViewById(R.id.widget_horizontal_situation_indicator);
        gimbalAdjustDone = findViewById(R.id.fpv_gimbal_ok_btn);
        gimbalFineTuneWidget = findViewById(R.id.setting_menu_gimbal_fine_tune);
        mapWidget = findViewById(R.id.widget_map);

        initClickListener();
        MediaDataCenter.getInstance().getCameraStreamManager().addAvailableCameraUpdatedListener(availableCameraUpdatedListener);
        primaryFpvWidget.setOnFPVStreamSourceListener((devicePosition, lensType) -> cameraSourceProcessor.onNext(new CameraSource(devicePosition, lensType)));

        //小surfaceView放置在顶部，避免被大的遮挡
        secondaryFPVWidget.setSurfaceViewZOrderOnTop(true);
        secondaryFPVWidget.setSurfaceViewZOrderMediaOverlay(true);


        // Google Maps 사용 (gradle.properties GMAP_API_KEY + Manifest placeholder 이미 주입됨)
        // initMapLibreMap 대신 initGoogleMap: MapLibre 토큰 미설정으로 인한 흰 박스 해결
        mapWidget.initGoogleMap(map -> {
            DJIUiSettings uiSetting = map.getUiSettings();
            if (uiSetting != null) {
                uiSetting.setZoomControlsEnabled(false);
            }
        });
        mapWidget.onCreate(savedInstanceState);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));

        //实现RTK监测网络，并自动重连机制
        DJINetworkManager.getInstance().addNetworkStatusListener(networkStatusListener);

        initRtmpPanel();
    }

    private void isGimableAdjustClicked(BroadcastValues broadcastValues) {
        if (mDrawerLayout.isDrawerOpen(GravityCompat.END)) {
            mDrawerLayout.closeDrawers();
        }
        horizontalSituationIndicatorWidget.setVisibility(View.GONE);
        if (gimbalFineTuneWidget != null) {
            gimbalFineTuneWidget.setVisibility(View.VISIBLE);
        }
    }

    // 웨이포인트 계획 화면 클래스 경로 (sample 모듈 의존 없이 문자열로 참조)
    private static final String WAYPOINT_ACTIVITY_CLASS = "dji.sampleV5.aircraft.WaypointPlanningActivity";

    private void initClickListener() {
        secondaryFPVWidget.setOnClickListener(v -> swapVideoSource());

        Button btnWaypoint = findViewById(R.id.btn_waypoint_planning);
        if (btnWaypoint != null) {
            btnWaypoint.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent();
                    intent.setClassName(getPackageName(), WAYPOINT_ACTIVITY_CLASS);
                    startActivity(intent);
                } catch (Exception e) {
                    LogUtils.e(TAG, "WaypointPlanningActivity를 열 수 없습니다: " + e.getMessage());
                }
            });
        }

        if (settingWidget != null) {
            settingWidget.setOnClickListener(v -> toggleRightDrawer());
        }

        // Setup top bar state callbacks
        SystemStatusWidget systemStatusWidget = topBarPanel.getSystemStatusWidget();
        if (systemStatusWidget != null) {
            systemStatusWidget.setOnClickListener(v -> ViewExtensions.toggleVisibility(systemStatusListPanelWidget));
        }

        SimulatorIndicatorWidget simulatorIndicatorWidget = topBarPanel.getSimulatorIndicatorWidget();
        if (simulatorIndicatorWidget != null) {
            simulatorIndicatorWidget.setOnClickListener(v -> ViewExtensions.toggleVisibility(simulatorControlWidget));
        }
        gimbalAdjustDone.setOnClickListener(view -> {
            horizontalSituationIndicatorWidget.setVisibility(View.VISIBLE);
            if (gimbalFineTuneWidget != null) {
                gimbalFineTuneWidget.setVisibility(View.GONE);
            }

        });
    }

    private void toggleRightDrawer() {
        mDrawerLayout.openDrawer(GravityCompat.END);
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        mapWidget.onDestroy();
        MediaDataCenter.getInstance().getCameraStreamManager().removeAvailableCameraUpdatedListener(availableCameraUpdatedListener);
        DJINetworkManager.getInstance().removeNetworkStatusListener(networkStatusListener);
        if (liveStreamManager != null) {
            liveStreamManager.removeLiveStreamStatusListener(rtmpStatusListener);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapWidget.onResume();
        compositeDisposable = new CompositeDisposable();
        compositeDisposable.add(systemStatusListPanelWidget.closeButtonPressed()
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(pressed -> {
                    if (pressed) {
                        ViewExtensions.hide(systemStatusListPanelWidget);
                    }
                }));
        compositeDisposable.add(simulatorControlWidget.getUIStateUpdates()
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(simulatorControlWidgetState -> {
                    if (simulatorControlWidgetState instanceof SimulatorControlWidget.UIState.VisibilityUpdated) {
                        if (((SimulatorControlWidget.UIState.VisibilityUpdated) simulatorControlWidgetState).isVisible()) {
                            hideOtherPanels(simulatorControlWidget);
                        }
                    }
                }));
        compositeDisposable.add(cameraSourceProcessor.toFlowable()
                .observeOn(SchedulerProvider.io())
                .throttleLast(500, TimeUnit.MILLISECONDS)
                .subscribeOn(SchedulerProvider.io())
                .subscribe(result -> runOnUiThread(() -> onCameraSourceUpdated(result.devicePosition, result.lensType)))
        );
        compositeDisposable.add(ObservableInMemoryKeyedStore.getInstance()
                .addObserver(UXKeys.create(GlobalPreferenceKeys.GIMBAL_ADJUST_CLICKED))
                .observeOn(SchedulerProvider.ui())
                .subscribe(this::isGimableAdjustClicked));
        ViewUtil.setKeepScreen(this, true);
    }

    @Override
    protected void onPause() {
        if (compositeDisposable != null) {
            compositeDisposable.dispose();
            compositeDisposable = null;
        }
        mapWidget.onPause();
        super.onPause();
        ViewUtil.setKeepScreen(this, false);
    }
    //endregion

    private void hideOtherPanels(@Nullable View widget) {
        View[] panels = {
                simulatorControlWidget
        };

        for (View panel : panels) {
            if (widget != panel) {
                panel.setVisibility(View.GONE);
            }
        }
    }

    private void updateFPVWidgetSource(List<ComponentIndexType> availableCameraList) {
        LogUtils.i(TAG, JsonUtil.toJson(availableCameraList));
        if (availableCameraList == null) {
            return;
        }

        ArrayList<ComponentIndexType> cameraList = new ArrayList<>(availableCameraList);

        //没有数据
        if (cameraList.isEmpty()) {
            secondaryFPVWidget.setVisibility(View.GONE);
            return;
        }

        //仅一路数据
        if (cameraList.size() == 1) {
            primaryFpvWidget.updateVideoSource(availableCameraList.get(0));
            secondaryFPVWidget.setVisibility(View.GONE);
            return;
        }

        //大于两路数据
        ComponentIndexType primarySource = getSuitableSource(cameraList, ComponentIndexType.LEFT_OR_MAIN);
        primaryFpvWidget.updateVideoSource(primarySource);
        cameraList.remove(primarySource);

        ComponentIndexType secondarySource = getSuitableSource(cameraList, ComponentIndexType.FPV);
        secondaryFPVWidget.updateVideoSource(secondarySource);

        secondaryFPVWidget.setVisibility(View.VISIBLE);
    }

    private ComponentIndexType getSuitableSource(List<ComponentIndexType> cameraList, ComponentIndexType defaultSource) {
        if (cameraList.contains(ComponentIndexType.LEFT_OR_MAIN)) {
            return ComponentIndexType.LEFT_OR_MAIN;
        } else if (cameraList.contains(ComponentIndexType.RIGHT)) {
            return ComponentIndexType.RIGHT;
        } else if (cameraList.contains(ComponentIndexType.UP)) {
            return ComponentIndexType.UP;
        } else if (cameraList.contains(ComponentIndexType.PORT_1)) {
            return ComponentIndexType.PORT_1;
        } else if (cameraList.contains(ComponentIndexType.PORT_2)) {
            return ComponentIndexType.PORT_2;
        } else if (cameraList.contains(ComponentIndexType.PORT_3)) {
            return ComponentIndexType.PORT_4;
        } else if (cameraList.contains(ComponentIndexType.PORT_4)) {
            return ComponentIndexType.PORT_4;
        } else if (cameraList.contains(ComponentIndexType.VISION_ASSIST)) {
            return ComponentIndexType.VISION_ASSIST;
        }
        return defaultSource;
    }

    private void onCameraSourceUpdated(ComponentIndexType devicePosition, CameraLensType lensType) {
        LogUtils.i(LogPath.SAMPLE, "onCameraSourceUpdated", devicePosition, lensType);
        if (devicePosition == lastDevicePosition && lensType == lastLensType) {
            return;
        }
        lastDevicePosition = devicePosition;
        lastLensType = lensType;
        updateViewVisibility(devicePosition, lensType);
        updateInteractionEnabled();
        //如果无需使能或者显示的，也就没有必要切换了。
        if (fpvInteractionWidget.isInteractionEnabled()) {
            fpvInteractionWidget.updateCameraSource(devicePosition, lensType);
        }
        if (lensControlWidget.getVisibility() == View.VISIBLE) {
            lensControlWidget.updateCameraSource(devicePosition, lensType);
        }
        if (ndviCameraPanel.getVisibility() == View.VISIBLE) {
            ndviCameraPanel.updateCameraSource(devicePosition, lensType);
        }
        if (visualCameraPanel.getVisibility() == View.VISIBLE) {
            visualCameraPanel.updateCameraSource(devicePosition, lensType);
        }
        if (autoExposureLockWidget.getVisibility() == View.VISIBLE) {
            autoExposureLockWidget.updateCameraSource(devicePosition, lensType);
        }
        if (focusModeWidget.getVisibility() == View.VISIBLE) {
            focusModeWidget.updateCameraSource(devicePosition, lensType);
        }
        if (focusExposureSwitchWidget.getVisibility() == View.VISIBLE) {
            focusExposureSwitchWidget.updateCameraSource(devicePosition, lensType);
        }
        if (cameraControlsWidget.getVisibility() == View.VISIBLE) {
            cameraControlsWidget.updateCameraSource(devicePosition, lensType);
        }
        if (focalZoomWidget.getVisibility() == View.VISIBLE) {
            focalZoomWidget.updateCameraSource(devicePosition, lensType);
        }
        if (horizontalSituationIndicatorWidget.getVisibility() == View.VISIBLE) {
            horizontalSituationIndicatorWidget.updateCameraSource(devicePosition, lensType);
        }
    }

    private void updateViewVisibility(ComponentIndexType devicePosition, CameraLensType lensType) {
        //只在fpv下显示
        pfvFlightDisplayWidget.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.VISIBLE : View.INVISIBLE);

        //fpv下不显示
        lensControlWidget.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.INVISIBLE : View.VISIBLE);
        ndviCameraPanel.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.INVISIBLE : View.VISIBLE);
        visualCameraPanel.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.INVISIBLE : View.VISIBLE);
        autoExposureLockWidget.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.INVISIBLE : View.VISIBLE);
        focusModeWidget.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.INVISIBLE : View.VISIBLE);
        focusExposureSwitchWidget.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.INVISIBLE : View.VISIBLE);
        cameraControlsWidget.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.INVISIBLE : View.VISIBLE);
        focalZoomWidget.setVisibility(CameraUtil.isFPVTypeView(devicePosition) ? View.INVISIBLE : View.VISIBLE);
        horizontalSituationIndicatorWidget.setSimpleModeEnable(CameraUtil.isFPVTypeView(devicePosition));

        //只在部分len下显示
        ndviCameraPanel.setVisibility(CameraUtil.isSupportForNDVI(lensType) ? View.VISIBLE : View.INVISIBLE);
    }

    /**
     * Swap the video sources of the FPV and secondary FPV widgets.
     */
    private void swapVideoSource() {
        ComponentIndexType primarySource = primaryFpvWidget.getWidgetModel().getCameraIndex();
        ComponentIndexType secondarySource = secondaryFPVWidget.getWidgetModel().getCameraIndex();
        //两个source都存在的情况下才进行切换
        if (primarySource != ComponentIndexType.UNKNOWN && secondarySource != ComponentIndexType.UNKNOWN) {
            primaryFpvWidget.updateVideoSource(secondarySource);
            secondaryFPVWidget.updateVideoSource(primarySource);
        }
    }

    private void updateInteractionEnabled() {
        fpvInteractionWidget.setInteractionEnabled(!CameraUtil.isFPVTypeView(primaryFpvWidget.getWidgetModel().getCameraIndex()));
    }

    // ──────────────────────────────────────────────
    // RTMP 제어 패널
    // ──────────────────────────────────────────────

    private void initRtmpPanel() {
        cardRtmpPanel = findViewById(R.id.card_rtmp_panel);
        btnRtmpToggle = findViewById(R.id.btn_rtmp_toggle);
        etRtmpUrl = findViewById(R.id.et_rtmp_url);
        btnRtmpStart = findViewById(R.id.btn_rtmp_start);
        btnRtmpStop = findViewById(R.id.btn_rtmp_stop);
        tvRtmpStatus = findViewById(R.id.tv_rtmp_status);
        tvRtmpInfo = findViewById(R.id.tv_rtmp_info);

        // RTMP 토글 버튼: 패널 열기/닫기
        if (btnRtmpToggle != null) {
            btnRtmpToggle.setOnClickListener(v -> {
                if (cardRtmpPanel == null) return;
                boolean visible = cardRtmpPanel.getVisibility() == View.VISIBLE;
                cardRtmpPanel.setVisibility(visible ? View.GONE : View.VISIBLE);
            });
        }

        // 닫기(✕) 버튼
        Button btnRtmpClose = findViewById(R.id.btn_rtmp_close);
        if (btnRtmpClose != null) {
            btnRtmpClose.setOnClickListener(v -> {
                if (cardRtmpPanel != null) cardRtmpPanel.setVisibility(View.GONE);
            });
        }

        liveStreamManager = MediaDataCenter.getInstance().getLiveStreamManager();
        liveStreamManager.addLiveStreamStatusListener(rtmpStatusListener);

        btnRtmpStart.setOnClickListener(v -> {
            String url = etRtmpUrl.getText().toString().trim();
            if (TextUtils.isEmpty(url)) {
                tvRtmpStatus.setText("Status: URL을 입력하세요");
                Toast.makeText(this, "RTMP URL을 입력하세요", Toast.LENGTH_SHORT).show();
                return;
            }
            if (isRtmpStreaming) {
                Toast.makeText(this, "이미 송출 중입니다", Toast.LENGTH_SHORT).show();
                return;
            }

            // ── 1. 설정 구성 로그 ──
            String cameraIndexStr = ComponentIndexType.LEFT_OR_MAIN.name();
            LogUtils.d(TAG, "[RTMP] startStream 준비 url=" + url + " cameraIndex=" + cameraIndexStr);

            // ── 2. setLiveStreamSettings 적용 ──
            LiveStreamSettings settings = new LiveStreamSettings.Builder()
                    .setLiveStreamType(LiveStreamType.RTMP)
                    .setRtmpSettings(new RtmpSettings.Builder().setUrl(url).build())
                    .build();
            liveStreamManager.setLiveStreamSettings(settings);
            LogUtils.d(TAG, "[RTMP] setLiveStreamSettings 완료 type=RTMP url=" + url);

            // ── 3. setCameraIndex 적용 ──
            liveStreamManager.setCameraIndex(ComponentIndexType.LEFT_OR_MAIN);
            LogUtils.d(TAG, "[RTMP] setCameraIndex=" + cameraIndexStr);

            tvRtmpStatus.setText("Status: Connecting...");
            tvRtmpInfo.setText("URL: " + url);
            btnRtmpStart.setEnabled(false);
            btnRtmpStop.setEnabled(false);

            // ── 4. startStream 호출 ──
            liveStreamManager.startStream(new CommonCallbacks.CompletionCallback() {
                @Override
                public void onSuccess() {
                    boolean nowStreaming = liveStreamManager.isStreaming();
                    LogUtils.d(TAG, "[RTMP] startStream onSuccess, isStreaming()=" + nowStreaming);
                    runOnUiThread(() ->
                        tvRtmpInfo.setText("URL: " + url
                                + "\nstartStream → SUCCESS"
                                + "\nisStreaming()=" + nowStreaming
                                + "\n(실제 영상 전송 여부는 StatusListener resolution 값으로 확인)")
                    );
                }

                @Override
                public void onFailure(IDJIError error) {
                    String code = error != null ? String.valueOf(error.errorCode()) : "null";
                    String desc = error != null ? error.description()               : "unknown";
                    LogUtils.e(TAG, "[RTMP] startStream onFailure code=" + code + " desc=" + desc);
                    runOnUiThread(() -> {
                        isRtmpStreaming = false;
                        tvRtmpStatus.setText("Status: Error [" + code + "] " + desc);
                        tvRtmpInfo.setText("startStream FAILED\ncode=" + code + "\n" + desc);
                        btnRtmpStart.setEnabled(true);
                        btnRtmpStop.setEnabled(false);
                        Toast.makeText(DefaultLayoutActivity.this,
                                "RTMP 시작 실패: " + desc, Toast.LENGTH_LONG).show();
                    });
                }
            });
        });

        btnRtmpStop.setOnClickListener(v -> {
            if (!isRtmpStreaming) {
                Toast.makeText(this, "송출 중이 아닙니다", Toast.LENGTH_SHORT).show();
                return;
            }
            LogUtils.d(TAG, "[RTMP] stopStream 요청 isStreaming()=" + liveStreamManager.isStreaming());
            liveStreamManager.stopStream(new CommonCallbacks.CompletionCallback() {
                @Override
                public void onSuccess() {
                    LogUtils.d(TAG, "[RTMP] stopStream onSuccess, isStreaming()=" + liveStreamManager.isStreaming());
                    runOnUiThread(() -> {
                        isRtmpStreaming = false;
                        tvRtmpStatus.setText("Status: Idle");
                        tvRtmpInfo.setText("--");
                        btnRtmpStart.setEnabled(true);
                        btnRtmpStop.setEnabled(false);
                    });
                }

                @Override
                public void onFailure(IDJIError error) {
                    String desc = error != null ? error.description() : "unknown";
                    LogUtils.e(TAG, "RTMP stopStream onFailure: " + desc);
                    runOnUiThread(() ->
                            Toast.makeText(DefaultLayoutActivity.this,
                                    "RTMP 정지 실패: " + desc, Toast.LENGTH_LONG).show()
                    );
                }
            });
        });
    }

    // ──────────────────────────────────────────────

    private static class CameraSource {
        ComponentIndexType devicePosition;
        CameraLensType lensType;

        public CameraSource(ComponentIndexType devicePosition, CameraLensType lensType) {
            this.devicePosition = devicePosition;
            this.lensType = lensType;
        }
    }

    @Override
    public void onBackPressed() {
        if (mDrawerLayout.isDrawerOpen(GravityCompat.END)) {
            mDrawerLayout.closeDrawers();
        } else {
            super.onBackPressed();
        }
    }
}
