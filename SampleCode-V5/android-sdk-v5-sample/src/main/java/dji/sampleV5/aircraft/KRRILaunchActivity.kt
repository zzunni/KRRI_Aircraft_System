package dji.sampleV5.aircraft

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import dji.sampleV5.aircraft.models.MSDKManagerVM
import dji.sampleV5.aircraft.models.globalViewModels
import dji.v5.common.utils.GeoidManager
import dji.v5.utils.common.LogUtils
import dji.v5.utils.common.PermissionUtil
import dji.v5.ux.core.communication.DefaultGlobalPreferences
import dji.v5.ux.core.communication.GlobalPreferencesManager
import dji.v5.ux.core.util.UxSharedPreferencesUtil
import dji.v5.ux.sample.showcase.defaultlayout.DefaultLayoutActivity

/**
 * KRRI 브랜딩 시작 화면.
 * SDK 초기화/등록 상태를 표시하고, 성공 시 FPV 비행 화면으로 이동한다.
 */
class KRRILaunchActivity : AppCompatActivity() {

    private val tag = LogUtils.getTag(this)
    private val msdkManagerVM: MSDKManagerVM by globalViewModels()
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tvStatus: TextView
    private var isNavigated = false  // 중복 이동 방지

    private val permissionArray = arrayListOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.KILL_BACKGROUND_PROCESSES,
        Manifest.permission.ACCESS_COARSE_LOCATION,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ).apply {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
            add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_krri_launch)
        tvStatus = findViewById(R.id.tv_launch_status)

        // 런처에서 재진입 시 중복 실행 방지 (업계 표준)
        if (!isTaskRoot
            && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
            && Intent.ACTION_MAIN == intent.action
        ) {
            finish()
            return
        }

        tvStatus.text = getString(R.string.krri_status_init)
        observeSDKManager()
        checkPermissionAndRequest()
    }

    private fun observeSDKManager() {
        msdkManagerVM.lvInitProcess.observe(this) { (event, _) ->
            LogUtils.d(tag, "lvInitProcess: $event")
            // 초기화 이벤트 중 상태를 업데이트 (등록 성공 전까지만)
            if (!isNavigated) {
                tvStatus.text = getString(R.string.krri_status_init)
            }
        }

        msdkManagerVM.lvRegisterState.observe(this) { (success, error) ->
            LogUtils.d(tag, "lvRegisterState: success=$success error=$error")
            if (success) {
                tvStatus.text = getString(R.string.krri_status_registered)
                // SDK 등록 직후 5초 대기 (기존 DJIMainActivity 동일한 안정화 대기)
                handler.postDelayed({
                    if (!isNavigated) navigateToFpv()
                }, 5000)
            } else {
                val desc = error?.description() ?: getString(R.string.n_a)
                tvStatus.text = getString(R.string.krri_status_failed, desc)
                LogUtils.e(tag, "SDK 등록 실패: $desc")
            }
        }
    }

    private fun navigateToFpv() {
        isNavigated = true
        tvStatus.text = getString(R.string.krri_status_connected)
        LogUtils.d(tag, "FPV 화면으로 이동")

        // UX SDK 컴포넌트 초기화 (DJIAircraftMainActivity.prepareUxActivity()와 동일)
        UxSharedPreferencesUtil.initialize(this)
        GlobalPreferencesManager.initialize(DefaultGlobalPreferences(this))
        GeoidManager.getInstance().init(this)

        startActivity(Intent(this, DefaultLayoutActivity::class.java))
        finish()
    }

    // ── 권한 처리 ───────────────────────────────────────────

    override fun onResume() {
        super.onResume()
        // 권한이 이미 허용된 상태로 복귀했을 때 처리 불필요 — SDK는 Application에서 이미 시작됨
    }

    private fun checkPermissionAndRequest() {
        if (!checkPermission()) requestPermission()
    }

    private fun checkPermission(): Boolean =
        permissionArray.all { PermissionUtil.isPermissionGranted(this, it) }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        result.entries.forEach {
            if (!it.value) {
                requestPermission()
                return@forEach
            }
        }
    }

    private fun requestPermission() {
        requestPermissionLauncher.launch(permissionArray.toTypedArray())
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}
