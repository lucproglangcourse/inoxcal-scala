package inoxcal

import java.time.LocalDate

/** Unit tests for the Calendar class. The calendar is pinned to English so that the assertions do
  * not depend on the locale of the machine running the tests.
  */
/** Checks calendar calculations and rendered calendar grids. */
class CalendarTest extends munit.FunSuite:

  val calendar = Calendar.withLanguage("en")

  test("getDaysInMonth should return correct number of days"):
    assertEquals(calendar.getDaysInMonth(2024, 1), 31) // January
    assertEquals(calendar.getDaysInMonth(2024, 2), 29) // February (leap year)
    assertEquals(calendar.getDaysInMonth(2023, 2), 28) // February (non-leap year)
    assertEquals(calendar.getDaysInMonth(2024, 4), 30) // April
    assertEquals(calendar.getDaysInMonth(2024, 12), 31) // December

  test("isLeapYear should correctly identify leap years"):
    assert(calendar.isLeapYear(2024)) // Divisible by 4
    assert(!calendar.isLeapYear(2023)) // Not divisible by 4
    assert(!calendar.isLeapYear(1900)) // Divisible by 100 but not 400
    assert(calendar.isLeapYear(2000)) // Divisible by 400

  test("getDayOfWeek should return correct day of week"):
    // January 1, 2024 was a Monday (1)
    assertEquals(calendar.getDayOfWeek(2024, 1, 1), 1)
    // January 7, 2024 was a Sunday (0)
    assertEquals(calendar.getDayOfWeek(2024, 1, 7), 0)
    // December 25, 2024 is a Wednesday (3)
    assertEquals(calendar.getDayOfWeek(2024, 12, 25), 3)

  test("displayMonth should include month name and year in header"):
    val result = calendar.displayMonth(2024, 3)
    assert(result.contains("March 2024"))

  test("displayMonth should include day names header"):
    val result = calendar.displayMonth(2024, 3)
    assert(result.contains("Su Mo Tu We Th Fr Sa"))

  test("monthView should rotate weekdays and place dates under the rotated header"):
    val view = calendar.monthView(2024, 3, startingDay = 1)

    assertEquals(view.weekdays, Vector(1, 2, 3, 4, 5, 6, 0))
    assertEquals(view.weeks.head.days.head, None)
    assertEquals(view.weeks.head.days(4).map(_.toString), Some("2024-03-01"))
    assert(
      calendar
        .displayMonth(2024, 3, startingDay = 1, weekNumbers = false)
        .contains("Mo Tu We Th Fr Sa Su")
    )

  test("week-number rendering should include ISO week numbers"):
    val result = calendar.displayMonth(2024, 3, startingDay = 1, weekNumbers = true)

    assert(result.contains("Wk Mo Tu We Th Fr Sa Su"))
    assert(result.contains(" 9"))

  test("colored rendering should use TamboUI ANSI styles"):
    val colored = CalendarTextRenderer.renderMonthColored(calendar.monthView(2024, 3))

    assert(colored.contains("\u001b["))
    assert(colored.contains("March 2024"))

  test("displayMonth should format March 2024 correctly"):
    val result = calendar.displayMonth(2024, 3)
    val lines = result.split("\n")

    // Should have header, day names, and calendar grid
    assert(lines.length >= 3)

    // First line should be the header
    assert(lines(0).contains("March 2024"))

    // Second line should be day names
    assertEquals(lines(1), "Su Mo Tu We Th Fr Sa")

    // March 1, 2024 was a Friday, so it should start in the 6th column (index 5)
    val firstWeek = lines(2)
    assert(firstWeek.contains(" 1"))

    // Should contain all days 1-31
    val fullCalendar = result
    for day <- 1 to 31 do assert(fullCalendar.contains(f"$day%2d"))

  test("displayCurrentMonth should work without throwing exceptions"):
    val result = calendar.displayCurrentMonth()
    assert(result.nonEmpty)
    val currentYear = LocalDate.now().getYear
    assert(result.contains(currentYear.toString))

  test("displayYear should include year in header"):
    val result = calendar.displayYear(2024)
    assert(result.contains("2024"))

  test("displayYear should include all 12 months"):
    val result = calendar.displayYear(2024)
    val monthNames = calendar.getLocalizationManager.getAllMonthNames

    for monthName <- monthNames do assert(result.contains(monthName))

  test("displayCurrentYear should work without throwing exceptions"):
    val result = calendar.displayCurrentYear()
    assert(result.nonEmpty)
    val currentYear = LocalDate.now().getYear
    assert(result.contains(currentYear.toString))

  test("calendar grid should be properly aligned"):
    val result = calendar.displayMonth(2024, 1)
    val lines = result.split("\n").drop(2) // Skip header and day names

    assert(lines.length >= 4)

    for line <- lines if line.nonEmpty do
      // Exactly 7 two-character day slots separated by single spaces
      assertEquals(line.length, 20)

  test("edge case: February in leap year vs non-leap year"):
    val leap2024 = calendar.displayMonth(2024, 2)
    val nonLeap2023 = calendar.displayMonth(2023, 2)

    assert(leap2024.contains("29"))
    assert(!nonLeap2023.contains("29"))

  test("edge case: months with 30 vs 31 days"):
    val april = calendar.displayMonth(2024, 4) // 30 days
    val may = calendar.displayMonth(2024, 5) // 31 days

    assert(!april.contains("31"))
    assert(may.contains("31"))
