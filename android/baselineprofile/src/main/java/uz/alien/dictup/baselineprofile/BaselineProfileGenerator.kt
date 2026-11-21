package uz.alien.dictup.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Asosiy yo'l: ishga tushish → bosh ekran → kitob → unitlar → dars (so'zlar ro'yxati) → orqaga.
 * Birinchi ishga tushishda Welcome animatsiyasi o'zi tugaydi, shuning uchun bosh ekran uzoqroq kutiladi.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startupAndLesson() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()

        device.wait(Until.hasObject(By.text("Vocabulary Books")), 30_000)
        device.findObject(By.text("Beginner book"))?.click() ?: return@collect
        device.wait(Until.hasObject(By.text("Choice Unit")), 5_000)

        device.findObject(By.text("Unit 1"))?.click()
        device.wait(Until.hasObject(By.text("Keyingi unit")), 5_000)
        device.findObject(By.scrollable(true))?.let {
            it.setGestureMargin(device.displayWidth / 5)
            it.fling(Direction.DOWN)
            it.fling(Direction.UP)
        }
        device.pressBack()
        device.wait(Until.hasObject(By.text("Choice Unit")), 5_000)
        device.pressBack()
        device.wait(Until.hasObject(By.text("Vocabulary Books")), 5_000)
    }

    private companion object {
        const val PACKAGE = "uz.alien.dictup.staging"
    }
}
