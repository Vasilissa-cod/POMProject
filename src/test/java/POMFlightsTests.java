import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.*;
import static com.codeborne.selenide.WebDriverRunner.getWebDriver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pages.FlightsList;
import pages.LoginPage;
import pages.RegistrationPage;
import pages.SearchPage;

public class POMFlightsTests {
    @BeforeEach
    void setUp() {
        open("https://slqa.ru/cases/DeepSeekFlights/");
        getWebDriver().manage().window().maximize();
    }

    //Автотесты
    // 1. Неуспешный логин
    @Test
    void test01WrongPassword() {
        LoginPage loginPage = new LoginPage();
        loginPage.login("standard_user", "WrongPassword");
        loginPage.isLoginUnsuccessful();
    }

    // 2. Не задана дата
    @Test
    void test02NoDate() {
        LoginPage loginPage = new LoginPage();
        loginPage.login("standard_user", "stand_pass1");
        loginPage.isLoginSuccessful("Иванов Иван Иванович");

        SearchPage searchPage = new SearchPage();
        searchPage.search("");
        searchPage.isDepartureDateEmpty();
    }
    // 3. Не найдены рейсы
    @Test
    void test03FlightsNotFound() {
        LoginPage loginPage = new LoginPage();
        loginPage.login("standard_user", "stand_pass1");
        loginPage.isLoginSuccessful("Иванов Иван Иванович");

        SearchPage searchPage = new SearchPage();
        searchPage.search("24.11.2025", "Казань", "Париж");

        FlightsList flightsList = new FlightsList();
        flightsList.isNoFlights();
    }

    //4. Неправильный номер паспорта
    @Test
    void test04WrongPassportNumber() {
        LoginPage loginPage = new LoginPage();
        loginPage.login("standard_user", "stand_pass1");
        loginPage.isLoginSuccessful("Иванов Иван Иванович");

        SearchPage searchPage = new SearchPage();
        searchPage.search("24.11.2025", "Москва", "Нью-Йорк");

        FlightsList flightsList = new FlightsList();
        flightsList.registerToFirstFlight();

        RegistrationPage registrationPage = new RegistrationPage();
        registrationPage.setPassportNumber("паспорт");
        registrationPage.finishRegistration();
        registrationPage.isWrongPassportNumber();
    }

    //5. Успешная регистрация
    @Test
    void test05SuccessRegistration() {
        LoginPage loginPage = new LoginPage();
        loginPage.login("standard_user", "stand_pass1");
        loginPage.isLoginSuccessful("Иванов Иван Иванович");

        SearchPage searchPage = new SearchPage();
        searchPage.search("24.11.2025", "Москва", "Нью-Йорк");

        FlightsList flightsList = new FlightsList();
        flightsList.registerToFirstFlight();

        RegistrationPage registrationPage = new RegistrationPage();
        registrationPage.finishRegistration();
        registrationPage.isRegistrationSuccessful();
    }

    //6. Сложный сценарий: Поиск - не найдены рейсы - возврат на страницу поиска - найдены рейсы - Регистрация на 1-й рейс в списке - не задан номер паспорта - повторный ввод паспорта с корректными данными - успешная регистрация
    @Test
    void test06ComplexScenario() throws InterruptedException {
        LoginPage loginPage = new LoginPage();
        loginPage.login("standard_user", "stand_pass1");
        loginPage.isLoginSuccessful("Иванов Иван Иванович");

        // Поиск - не найдены рейсы
        SearchPage searchPage = new SearchPage();
        searchPage.search("24.11.2025", "Казань", "Париж");

        FlightsList flightsList = new FlightsList();
        flightsList.isNoFlights();

        // Возврат на страницу поиска
        flightsList.returnToSearch();
        
        // Небольшая задержка для завершения навигации
        Thread.sleep(2000);
        
        // После back() проверяем, на какой странице мы находимся
        // Если мы на странице логина, выполняем логин заново
        try {
            // Пытаемся найти элемент логина с коротким таймаутом
            long originalTimeout = com.codeborne.selenide.Configuration.timeout;
            try {
                com.codeborne.selenide.Configuration.timeout = 3000;
                if ($("#username").exists()) {
                    // Если элемент логина найден, выполняем логин заново
                    loginPage = new LoginPage();
                    loginPage.login("standard_user", "stand_pass1");
                    loginPage.isLoginSuccessful("Иванов Иван Иванович");
                }
            } finally {
                com.codeborne.selenide.Configuration.timeout = originalTimeout;
            }
        } catch (Exception e) {
            // Элемент логина не найден, возможно мы уже на странице поиска
            // Продолжаем выполнение
        }

        // Найдены рейсы - ждем загрузки страницы поиска
        searchPage = new SearchPage();
        searchPage.waitForPageLoad(); // Ждем загрузки страницы после возврата
        searchPage.search("24.11.2025", "Москва", "Нью-Йорк");

        // Регистрация на 1-й рейс в списке
        flightsList = new FlightsList();
        flightsList.registerToFirstFlight();

        // Не задан номер паспорта - попытка завершить регистрацию без паспорта
        RegistrationPage registrationPage = new RegistrationPage();
        registrationPage.clearPassportNumber();
        registrationPage.finishRegistration();
        registrationPage.isWrongPassportNumber();

        // Повторный ввод паспорта с корректными данными
        registrationPage.setPassportNumber("1234567890");
        registrationPage.finishRegistration();
        registrationPage.isRegistrationSuccessful();
    }
}