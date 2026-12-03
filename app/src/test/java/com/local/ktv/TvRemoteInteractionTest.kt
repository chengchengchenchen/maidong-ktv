package com.local.ktv

import android.app.Activity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.SeekBar
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = android.app.Application::class)
class TvRemoteInteractionTest {
    @Test fun remoteSeekClampsAtBothEndsAndMovesPlaybackOncePerPress() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val slider = SeekBar(activity).apply { max = 120000; progress = 118000 }
        val seeks = mutableListOf<Int>()
        slider.bindRemoteSeek { seeks.add(it) }
        fun press(key: Int) {
            slider.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
            slider.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
        }
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        slider.progress = 1000
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        assertEquals(listOf(120000, 114000, 0), seeks)
        assertEquals(0, slider.progress)
    }

    @Test fun downloadProgressKeepsTheFocusedSongCardAttached() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val list = ListView(activity).apply { setItemsCanFocus(true) }
        val songs = listOf("1", "2").map { Song().apply { id = it; title = it } }
        var progress = 0
        val adapter = SongListAdapter(activity, songs, "catalog", 0, View.NO_ID, View.NO_ID,
            { song -> SongRowState(downloading = song.id == "2", progress = progress) },
            SongListCallbacks({}, {}, {}, {}, {}, {}))
        list.adapter = adapter
        activity.setContentView(list)
        list.measure(View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY))
        list.layout(0, 0, 800, 500)
        val card = (list.getChildAt(0) as ViewGroup).getChildAt(1)
        card.isFocusableInTouchMode = true
        assertTrue(card.requestFocus())
        progress = 64
        assertTrue(adapter.refreshVisibleStates(list))
        assertSame(card, list.findFocus())
        assertSame(card, (list.getChildAt(0) as ViewGroup).getChildAt(1))
        assertTrue(card.contentDescription.toString().contains("64"))
    }

    @Test fun downFromRightColumnReachesNextPageAndUpReturnsToSameColumn() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val root = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val back = Button(activity)
        val previous = Button(activity)
        val next = Button(activity)
        val list = ListView(activity).apply { setItemsCanFocus(true) }
        root.addView(back)
        root.addView(list, LinearLayout.LayoutParams(600, 300))
        root.addView(previous)
        root.addView(next)
        list.adapter = object : BaseAdapter() {
            override fun getCount() = 2
            override fun getItem(position: Int) = position
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, recycled: View?, parent: ViewGroup) = LinearLayout(activity).apply {
                repeat(2) { addView(Button(activity).apply { isFocusableInTouchMode = true }) }
            }
        }
        activity.setContentView(root)
        root.measure(View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(700, View.MeasureSpec.EXACTLY))
        root.layout(0, 0, 800, 700)
        val right = (list.getChildAt(1) as ViewGroup).getChildAt(1)
        next.isFocusableInTouchMode = true
        assertTrue(right.requestFocus())
        assertTrue(TvListNavigation.handle(list, back, previous, next, KeyEvent.KEYCODE_DPAD_DOWN))
        assertSame(next, root.findFocus())
        assertTrue(TvListNavigation.handle(list, back, previous, next, KeyEvent.KEYCODE_DPAD_UP))
        assertSame(right, root.findFocus())
    }
}
