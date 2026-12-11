package `in`.murad.a4photosheet

import android.app.Application
import `in`.murad.a4photosheet.portrait.MlKitPortraitSegmenter
import `in`.murad.a4photosheet.portrait.PortraitProcessor
import `in`.murad.a4photosheet.portrait.PortraitSegmenter

class A4PhotoSheetApplication : Application() {

    private lateinit var segmenter: PortraitSegmenter
    private lateinit var portraitProcessor: PortraitProcessor

    override fun onCreate() {
        super.onCreate()

        // Initialize ML Kit segmenter
        segmenter = MlKitPortraitSegmenter.create(this)

        // Initialize portrait processor
        portraitProcessor = PortraitProcessor(this, segmenter)
    }

    fun getSegmenter(): PortraitSegmenter = segmenter

    fun getPortraitProcessor(): PortraitProcessor = portraitProcessor
}
