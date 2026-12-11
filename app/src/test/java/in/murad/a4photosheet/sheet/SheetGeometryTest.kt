package `in`.murad.a4photosheet.sheet

import `in`.murad.a4photosheet.presets.LayoutPreset
import `in`.murad.a4photosheet.presets.PhotoSize
import `in`.murad.a4photosheet.presets.SheetLayout
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.Test

class SheetGeometryTest {

    @Test
    fun `Portrait A4 5mm margins 2mm gaps 35x45mm yields 5x6 = 30 copies`() {
        val layout = SheetLayout(
            photoSize = PhotoSize.SIZE_35x45,
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT,
            marginLeftMm = 5.0,
            marginRightMm = 5.0,
            marginTopMm = 5.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 2.0,
            gapVerticalMm = 2.0,
            quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
        )

        val result = SheetGeometry.createLayout(layout)

        assertThat(result.capacity.columns).isEqualTo(5)
        assertThat(result.capacity.rows).isEqualTo(6)
        assertThat(result.capacity.photosPerPage).isEqualTo(30)
        assertThat(result.pageCount).isEqualTo(1)
        assertThat(result.totalPhotos).isEqualTo(30)
    }

    @Test
    fun `31 copies produces 30 + 1 pages`() {
        val layout = SheetLayout(
            photoSize = PhotoSize.SIZE_35x45,
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT,
            marginLeftMm = 5.0,
            marginRightMm = 5.0,
            marginTopMm = 5.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 2.0,
            gapVerticalMm = 2.0,
            quantityMode = LayoutPreset.QuantityMode.SPECIFIC_QUANTITY,
            specificQuantity = 31
        )

        val result = SheetGeometry.createLayout(layout)

        assertThat(result.capacity.photosPerPage).isEqualTo(30)
        assertThat(result.pageCount).isEqualTo(2)
        assertThat(result.totalPhotos).isEqualTo(31)
        assertThat(result.positions.size).isEqualTo(31)
        assertThat(result.positions.count { it.pageIndex == 0 }).isEqualTo(30)
        assertThat(result.positions.count { it.pageIndex == 1 }).isEqualTo(1)
    }

    @Test
    fun `two inch square has sides of 144 PDF points`() {
        val points = SheetGeometry.mmToPoints(50.8)
        assertThat(points).isCloseTo(144.0, org.assertj.core.data.Offset.offset(0.01))
    }

    @Test
    fun `exact-fit edge case`() {
        // Photo exactly fits usable width
        val layout = SheetLayout(
            photoSize = PhotoSize(100.0, 50.0, "100x50"),
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT,
            marginLeftMm = 5.0,
            marginRightMm = 5.0,
            marginTopMm = 5.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 0.0,
            gapVerticalMm = 0.0,
            quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
        )

        val result = SheetGeometry.createLayout(layout)
        // Usable width = 210 - 10 = 200, photo = 100 -> 2 columns
        assertThat(result.capacity.columns).isEqualTo(2)
    }

    @Test
    fun `asymmetric margins`() {
        val layout = SheetLayout(
            photoSize = PhotoSize.SIZE_35x45,
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT,
            marginLeftMm = 10.0,
            marginRightMm = 5.0,
            marginTopMm = 8.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 2.0,
            gapVerticalMm = 2.0,
            quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
        )

        val result = SheetGeometry.createLayout(layout)
        // Usable width = 210 - 15 = 195
        // floor((195 + 2) / (35 + 2)) = floor(197/37) = 5
        assertThat(result.capacity.columns).isEqualTo(5)
        // First photo at x = 10mm (left margin)
        val firstPos = result.positions.first { it.column == 0 && it.row == 0 }
        assertThat(firstPos.xMm).isEqualTo(10.0)
    }

    @Test
    fun `landscape orientation`() {
        val layout = SheetLayout(
            photoSize = PhotoSize.SIZE_35x45,
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.LANDSCAPE,
            marginLeftMm = 5.0,
            marginRightMm = 5.0,
            marginTopMm = 5.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 2.0,
            gapVerticalMm = 2.0,
            quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
        )

        val result = SheetGeometry.createLayout(layout)
        // Landscape: paper is 297 x 210
        // Photo rotated: 45 x 35
        // Usable: 287 x 200
        // cols = floor((287+2)/(45+2)) = floor(289/47) = 6
        // rows = floor((200+2)/(35+2)) = floor(202/37) = 5
        assertThat(result.capacity.columns).isEqualTo(6)
        assertThat(result.capacity.rows).isEqualTo(5)
        assertThat(result.capacity.photosPerPage).isEqualTo(30)
    }

    @Test
    fun `zero gaps`() {
        val layout = SheetLayout(
            photoSize = PhotoSize.SIZE_35x45,
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT,
            marginLeftMm = 5.0,
            marginRightMm = 5.0,
            marginTopMm = 5.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 0.0,
            gapVerticalMm = 0.0,
            quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
        )

        val result = SheetGeometry.createLayout(layout)
        // Usable: 200 x 287
        // cols = floor(200/35) = 5
        // rows = floor(287/45) = 6
        assertThat(result.capacity.columns).isEqualTo(5)
        assertThat(result.capacity.rows).isEqualTo(6)
    }

    @Test
    fun `oversized photo rejected`() {
        val layout = SheetLayout(
            photoSize = PhotoSize(300.0, 300.0, "huge"),
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT,
            marginLeftMm = 5.0,
            marginRightMm = 5.0,
            marginTopMm = 5.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 2.0,
            gapVerticalMm = 2.0,
            quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
        )

        val result = SheetGeometry.createLayout(layout)
        assertThat(result.capacity.photosPerPage).isEqualTo(0)
        assertThat(result.pageCount).isEqualTo(0)
    }

    @Test
    fun `rejects zero or negative photo sizes`() {
        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize(0.0, 45.0, "invalid"),
                quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
            )
        }.isInstanceOf(IllegalArgumentException::class.java)

        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize(-1.0, 45.0, "invalid"),
                quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `rejects negative margins`() {
        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize.SIZE_35x45,
                marginLeftMm = -1.0,
                quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `rejects negative gaps`() {
        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize.SIZE_35x45,
                gapHorizontalMm = -1.0,
                quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `rejects non-finite values`() {
        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize(Double.NaN, 45.0, "invalid"),
                quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
            )
        }.isInstanceOf(IllegalArgumentException::class.java)

        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize(Double.POSITIVE_INFINITY, 45.0, "invalid"),
                quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `rejects non-positive quantities`() {
        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize.SIZE_35x45,
                quantityMode = LayoutPreset.QuantityMode.SPECIFIC_QUANTITY,
                specificQuantity = 0
            )
        }.isInstanceOf(IllegalArgumentException::class.java)

        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize.SIZE_35x45,
                quantityMode = LayoutPreset.QuantityMode.SPECIFIC_QUANTITY,
                specificQuantity = -1
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `handles excessive copy counts with limit`() {
        assertThatThrownBy {
            SheetLayout(
                photoSize = PhotoSize.SIZE_35x45,
                quantityMode = LayoutPreset.QuantityMode.SPECIFIC_QUANTITY,
                specificQuantity = SheetGeometry.MAX_COPIES + 1
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `positions use top-left origin inside margins`() {
        val layout = SheetLayout(
            photoSize = PhotoSize.SIZE_35x45,
            paperOrientation = `in`.murad.a4photosheet.presets.PaperOrientation.PORTRAIT,
            marginLeftMm = 5.0,
            marginRightMm = 5.0,
            marginTopMm = 5.0,
            marginBottomMm = 5.0,
            gapHorizontalMm = 2.0,
            gapVerticalMm = 2.0,
            quantityMode = LayoutPreset.QuantityMode.FILL_ONE_SHEET
        )

        val result = SheetGeometry.createLayout(layout)

        // First position should be at margins
        val firstPos = result.positions.first { it.column == 0 && it.row == 0 }
        assertThat(firstPos.xMm).isEqualTo(5.0)
        assertThat(firstPos.yMm).isEqualTo(5.0)

        // Second column
        val secondCol = result.positions.first { it.column == 1 && it.row == 0 }
        assertThat(secondCol.xMm).isEqualTo(5.0 + 35.0 + 2.0)

        // Second row
        val secondRow = result.positions.first { it.column == 0 && it.row == 1 }
        assertThat(secondRow.yMm).isEqualTo(5.0 + 45.0 + 2.0)
    }
}
