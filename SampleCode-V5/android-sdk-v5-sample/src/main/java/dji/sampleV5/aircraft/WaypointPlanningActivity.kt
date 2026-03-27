package dji.sampleV5.aircraft

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.commit
import dji.sampleV5.aircraft.pages.WayPointV3Fragment
import dji.v5.utils.common.LogUtils

/**
 * 웨이포인트 계획 및 실행 화면.
 * 기존 WayPointV3Fragment를 단독 Activity로 감싸서
 * FPV 화면에서 직접 진입 가능하게 한다.
 */
class WaypointPlanningActivity : AppCompatActivity() {

    private val tag = LogUtils.getTag(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_waypoint_planning)

        // WayPointV3Fragment는 activityViewModels()를 사용하므로
        // 이 Activity가 ViewModel 스코프 오너가 된다.
        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                replace(R.id.waypoint_fragment_container, WayPointV3Fragment())
            }
        }

        LogUtils.d(tag, "WaypointPlanningActivity created")
    }

    override fun onBackPressed() {
        // TODO Phase 2: 미션 실행 중 뒤로가기 시 "미션이 실행 중입니다. 종료할까요?" 다이얼로그 추가
        super.onBackPressed()
    }
}
