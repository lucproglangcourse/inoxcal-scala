package inoxcal

import java.time.LocalDate
import mainargs.{Flag, ParserForMethods}

/** Tests for the command-line interface: option parsing, argument validation, and the text the
  * application prints. Assertions that involve localized output are compared against a calendar
  * built the same way as the application builds it, so the suite does not depend on the locale of
  * the machine running the tests.
  */
class InoxcalAppTest extends munit.FunSuite:

  private val l10n = new LocalizationManager(java.util.Locale.ENGLISH)

  /** Calendar using the same locale resolution as `InoxcalApp` by default. */
  private val defaultCalendar = new Calendar

  /** Capture what `body` prints to stdout, normalized to "\n" line endings. */
  private def captureOut(body: => Unit): String =
    val buffer = new java.io.ByteArrayOutputStream()
    Console.withOut(new java.io.PrintStream(buffer, true, "UTF-8")):
      body
    buffer.toString("UTF-8").replace("\r\n", "\n")

  test("mainargs parser should describe every supported option"):
    val helpText = ParserForMethods(InoxcalApp).helpText()

    assert(helpText.contains("inoxcal"))
    assert(helpText.contains("month"))
    assert(helpText.contains("year-view"))
    assert(helpText.contains("locale"))
    assert(helpText.contains("starting-day"))
    assert(helpText.contains("week-numbers"))
    assert(helpText.contains("color"))
    assert(helpText.contains("help"))

  test("localized help should add the translated description and examples"):
    val englishHelp = InoxcalApp.localizedHelp(l10n)
    assert(englishHelp.contains(l10n.getHelpDescription))
    assert(englishHelp.contains(l10n.getExamplesText))
    assert(englishHelp.contains("year-view"))

    val spanishHelp = InoxcalApp.localizedHelp(LocalizationManager.forLanguage("es"))
    assert(spanishHelp.contains("utilidad de calendario"))
    assert(spanishHelp.contains("--year-view"))

  test("month validation should accept 1-12 and reject everything else"):
    for month <- Calendar.MinMonth to Calendar.MaxMonth do
      assert(InoxcalApp.validateMonth(month, l10n).isRight)

    assert(InoxcalApp.validateMonth(0, l10n).isLeft)
    InoxcalApp.validateMonth(13, l10n) match
      case Left(message) =>
        assert(message.contains("13"))
        assert(message.contains("between 1 and 12"))
      case Right(_) => fail("month 13 should have been rejected")

    assert(l10n.getInvalidMonthError(13).contains("13"))
    assert(l10n.getInvalidMonthError(13).contains("between 1 and 12"))

  test("year validation should accept the documented range and reject everything else"):
    for year <- Seq(Calendar.MinYear, 2024, Calendar.MaxYear) do
      assert(InoxcalApp.validateYear(year, l10n).isRight)

    assert(InoxcalApp.validateYear(1899, l10n).isLeft)
    InoxcalApp.validateYear(3001, l10n) match
      case Left(message) =>
        assert(message.contains("3001"))
        assert(message.contains("between 1900 and 3000"))
      case Right(_) => fail("year 3001 should have been rejected")

    assert(l10n.getInvalidYearError(3001).contains("3001"))
    assert(l10n.getInvalidYearError(3001).contains("between 1900 and 3000"))

  test("starting-day validation should accept Sunday through Saturday"):
    for startingDay <- Calendar.MinStartingDay to Calendar.MaxStartingDay do
      assert(InoxcalApp.validateStartingDay(startingDay, l10n).isRight)

    InoxcalApp.validateStartingDay(-1, l10n) match
      case Left(message) =>
        assert(message.contains("-1"))
        assert(message.contains("between 0 and 6"))
      case Right(_) => fail("starting day -1 should have been rejected")

    assert(InoxcalApp.validateStartingDay(7, l10n).isLeft)

  test("Calendar methods should be accessible"):
    val march2024 = defaultCalendar.displayMonth(2024, 3)
    assert(march2024.contains("March 2024"))

    val year2024 = defaultCalendar.displayYear(2024)
    assert(year2024.contains("2024"))
    assert(year2024.contains("January"))
    assert(year2024.contains("December"))

  test("running without arguments should print the current month"):
    val output = captureOut(InoxcalApp.inoxcal())

    assertEquals(output, s"${defaultCalendar.displayCurrentMonth()}\n")

  test("running with a month and a year should print that month"):
    val output = captureOut(InoxcalApp.inoxcal(month = Some(3), year = Some(2024)))

    assertEquals(output, s"${defaultCalendar.displayMonth(2024, 3)}\n")
    assert(output.contains("March 2024"))

  test("running with only a month should use the current year"):
    val currentYear = LocalDate.now().getYear
    val output = captureOut(InoxcalApp.inoxcal(month = Some(3)))

    assertEquals(output, s"${defaultCalendar.displayMonth(currentYear, 3)}\n")

  test("running with only a year should print the whole year"):
    val output = captureOut(InoxcalApp.inoxcal(year = Some(2024)))

    assertEquals(output, s"${defaultCalendar.displayYear(2024)}\n")

  test("--year-view should take precedence over --month"):
    val output = captureOut(
      InoxcalApp.inoxcal(month = Some(3), year = Some(2024), yearView = Flag(true))
    )

    assertEquals(output, s"${defaultCalendar.displayYear(2024)}\n")
    assert(output.contains("December"))

  test("positional year should print the whole year"):
    val output = captureOut(InoxcalApp.inoxcal(positionalYear = Some(2024)))

    assertEquals(output, s"${defaultCalendar.displayYear(2024)}\n")

  test("positional and named years should be rejected together"):
    InoxcalApp.validateYearSources(Some(2024), Some(2025), l10n) match
      case Left(message) => assert(message.contains("either positionally"))
      case Right(_)      => fail("both year forms should have been rejected")

  test("--locale should translate the output"):
    val output = captureOut(
      InoxcalApp.inoxcal(month = Some(3), year = Some(2024), locale = Some("es"))
    )

    assertEquals(output, s"${Calendar.withLanguage("es").displayMonth(2024, 3)}\n")
    assert(output.contains("Marzo 2024"))
    assert(output.contains("Do Lu Ma Mi Ju Vi Sa"))

  test("starting day, week numbers, and color flags should be accepted"):
    val output = captureOut(
      InoxcalApp.inoxcal(
        month = Some(3),
        year = Some(2024),
        startingDay = 1,
        weekNumbers = Flag(true),
        color = Flag(true)
      )
    )

    assert(output.contains("Wk Mo Tu We Th Fr Sa Su"))
    assert(output.contains(" 9"))

  test("--help should print the localized help with the option list"):
    val output = captureOut(InoxcalApp.inoxcal(help = Flag(true)))

    assert(output.contains(l10n.getHelpDescription))
    assert(output.contains(l10n.getExamplesText))
    assert(output.contains("year-view"))

  test("a leading --help should print the localized help instead of mainargs help"):
    val output = captureOut(InoxcalApp.main(Array("--help")))

    assert(output.contains(l10n.getHelpDescription))
    assert(output.contains(l10n.getExamplesText))
    assert(output.contains("year-view"))

  test("--help should honor the requested locale"):
    val output = captureOut(InoxcalApp.main(Array("--help", "--locale", "es")))

    assert(output.contains("utilidad de calendario"))
    assert(output.contains("--year-view"))

    val longForm = captureOut(InoxcalApp.main(Array("--help", "--locale=fr")))
    assert(longForm.contains("utilitaire de calendrier"))

  test("-h should print the localized help as well"):
    val output = captureOut(InoxcalApp.main(Array("-h")))

    assert(output.contains(l10n.getHelpDescription))
    assert(output.contains("year-view"))
