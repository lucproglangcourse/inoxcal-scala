package inoxcal

import java.util.Locale

/** Checks localized names, messages, and locale fallback. */
class LocalizationManagerTest extends munit.FunSuite:

  private val english = LocalizationManager.forLanguage("en")
  private val spanish = LocalizationManager.forLanguage("es")
  private val french = LocalizationManager.forLanguage("fr")

  test("month names should be localized"):
    assertEquals(english.getMonthName(3), "March")
    assertEquals(spanish.getMonthName(3), "Marzo")
    assertEquals(french.getMonthName(3), "Mars")

  test("getAllMonthNames should return the twelve names in calendar order"):
    val names = english.getAllMonthNames
    assertEquals(names.size, 12)
    assertEquals(names.head, "January")
    assertEquals(names(5), "June")
    assertEquals(names.last, "December")

  test("getAllDayNames should return the seven names starting on Sunday"):
    assertEquals(english.getAllDayNames, IndexedSeq("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"))
    assertEquals(spanish.getAllDayNames.head, "Do")
    assertEquals(french.getAllDayNames.head, "Di")

  test("unsupported locales should fall back to English"):
    val german = LocalizationManager.forLanguage("de")
    assertEquals(german.getMonthName(3), "March")
    assertEquals(german.getDayName(3), "We")

  test("forLocale should build locales from a language and an optional region"):
    assertEquals(LocalizationManager.forLocale("es", "ES").getMonthName(3), "Marzo")
    assertEquals(LocalizationManager.forLocale("fr").getMonthName(3), "Mars")
    assertEquals(
      LocalizationManager.forLocale("de").getMonthName(3),
      "March"
    ) // falls back to English

  test("the default manager should use the JVM default locale"):
    val defaultLocale = new LocalizationManager(Locale.getDefault)

    assertEquals(
      new LocalizationManager().getCurrentLocale.toString,
      defaultLocale.getCurrentLocale.toString
    )

  test("invalid month errors should be localized and mention the value and the bounds"):
    assertEquals(
      english.getInvalidMonthError(13),
      "Invalid month: 13. Month must be between 1 and 12."
    )
    assert(spanish.getInvalidMonthError(13).contains("Mes inválido"))
    assert(spanish.getInvalidMonthError(13).contains("13"))
    assert(french.getInvalidMonthError(13).contains("Mois invalide"))

  test("invalid year errors should be localized and mention the value and the bounds"):
    assertEquals(
      english.getInvalidYearError(3001),
      "Invalid year: 3001. Year must be between 1900 and 3000."
    )
    assert(spanish.getInvalidYearError(3001).contains("Año inválido"))
    assert(french.getInvalidYearError(3001).contains("Année invalide"))

  test("every supported locale should resolve every key used by the application"):
    for manager <- Seq(english, spanish, french) do
      for month <- Calendar.MinMonth to Calendar.MaxMonth do
        assert(manager.getMonthName(month).nonEmpty)
      for dayOfWeek <- 0 to 6 do assert(manager.getDayName(dayOfWeek).nonEmpty)
      assert(manager.getHelpDescription.nonEmpty)
      assert(manager.getExamplesText.nonEmpty)
      assert(manager.getInvalidMonthError(0).nonEmpty)
      assert(manager.getInvalidYearError(0).nonEmpty)
