package inoxcal

import java.time.LocalDate

/** Integration tests for complete workflows and the exact formatting produced by the calendar. The
  * calendar is pinned to English so that the expectations do not depend on the locale of the
  * machine running the tests.
  */
class IntegrationTest extends munit.FunSuite:

  val calendar = Calendar.withLanguage("en")

  private val l10n = calendar.getLocalizationManager

  /** Split into lines, dropping the padding spaces of empty day slots. */
  private def gridLines(text: String): Seq[String] =
    text.split("\n").toSeq.map(_.stripTrailing)

  test("complete calendar workflow for known date"):
    // Test March 2024 - we know March 1, 2024 was a Friday
    val march2024 = calendar.displayMonth(2024, 3)

    // Verify structure
    val lines = march2024.split("\n")
    assert(lines.length >= 3)

    // Header should contain month and year
    assert(lines(0).contains("March"))
    assert(lines(0).contains("2024"))

    // Day names header
    assertEquals(lines(1), "Su Mo Tu We Th Fr Sa")

    // March 1st should be in the 6th position (Friday)
    val calendarLines = lines.drop(2)
    val firstWeek = calendarLines(0)

    // The first week should have spaces followed by " 1" in the Friday position
    assert(firstWeek.contains(" 1"))

    // Should contain all days of March
    for day <- 1 to 31 do assert(march2024.contains(f"$day%2d"))

  test("March 2024 should match the golden output documented in the README"):
    val expected = Seq(
      "    March 2024",
      "Su Mo Tu We Th Fr Sa",
      "                1  2",
      " 3  4  5  6  7  8  9",
      "10 11 12 13 14 15 16",
      "17 18 19 20 21 22 23",
      "24 25 26 27 28 29 30",
      "31"
    )

    assertEquals(gridLines(calendar.displayMonth(2024, 3)), expected)

  test("year view should show the year and all twelve month headers in order"):
    val lines = calendar.displayYear(2024).split("\n").toSeq

    assertEquals(lines.head.trim, "2024")

    // Months are stacked vertically and separated by one empty line
    assertEquals(lines.count(_.isEmpty), 11)

    val monthNames = l10n.getAllMonthNames
    for monthName <- monthNames do assert(lines.contains(s"    $monthName 2024"))

    val headerIndexes = monthNames.map(monthName => lines.indexOf(s"    $monthName 2024"))
    assertEquals(headerIndexes, headerIndexes.sorted)

  test("leap year February comparison"):
    val feb2024 = calendar.displayMonth(2024, 2) // Leap year
    val feb2023 = calendar.displayMonth(2023, 2) // Regular year

    // 2024 should have 29 days
    assert(feb2024.contains("29"))
    assert(!feb2024.contains("30"))

    // 2023 should only have 28 days
    assert(!feb2023.contains("29"))
    assert(feb2023.contains("28"))

  test("current date functionality"):
    val currentMonth = calendar.displayCurrentMonth()
    val currentYear = calendar.displayCurrentYear()
    val now = LocalDate.now()

    assert(currentMonth.contains(now.getYear.toString))
    assert(currentYear.contains(now.getYear.toString))

    // Current month should be non-empty
    assert(currentMonth.length > 50)

    // Current year should be much longer
    assert(currentYear.length > 1000)

  test("calendar formatting consistency"):
    // Test multiple months to ensure consistent formatting
    val months = (1 to 12).map(month => calendar.displayMonth(2024, month))

    for monthDisplay <- months do
      val lines = monthDisplay.split("\n")

      // Each month should have at least 3 lines (header, day names, calendar)
      assert(lines.length >= 3)

      // Day names line should always be the same
      assertEquals(lines(1), "Su Mo Tu We Th Fr Sa")

      // Header should contain a month name and year
      assert(lines(0).contains("2024"))

  test("Calendar is unbounded while the command line validates 1900-3000"):
    // The Calendar class itself accepts any proleptic Gregorian date
    val jan1 = calendar.displayMonth(1, 1)
    assert(jan1.contains("January"))
    assertEquals(calendar.getDaysInMonth(2024, 12), 31)

    // The command-line interface is the layer that enforces the documented range
    assert(InoxcalApp.validateYear(1, l10n).isLeft)
    assert(InoxcalApp.validateYear(Calendar.MinYear, l10n).isRight)
    assert(InoxcalApp.validateYear(Calendar.MaxYear, l10n).isRight)

    // Leap year edge cases
    assert(calendar.isLeapYear(2000)) // Divisible by 400
    assert(!calendar.isLeapYear(1900)) // Divisible by 100 but not 400
    assert(calendar.isLeapYear(2004)) // Divisible by 4
    assert(!calendar.isLeapYear(2003)) // Not divisible by 4

  test("days in month calculation for all months"):
    val expectedDays = Array(31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31) // 2024 is leap year

    for month <- 1 to 12 do
      assertEquals(calendar.getDaysInMonth(2024, month), expectedDays(month - 1))

    // Non-leap year February
    assertEquals(calendar.getDaysInMonth(2023, 2), 28)
