package colesico.zacepco.validator.t9n;

import colesico.framework.translation.Dictionary;
import colesico.framework.translation.assist.lang.Ru;
import colesico.framework.translation.assist.lang.Text;

@Dictionary
public interface ScriptValidationMessages {

    @Ru("Необходимо передать пакет сценария")
    @Text("Script package is required")
    String packageRequired(Object... args);

    @Ru("Схема метаданных должна быть задана в формате семантической версии")
    @Text("Metainfo schema must use semantic version notation")
    String schemaInvalid(Object... args);

    @Ru("Значение должно содержать только заглавные латинские буквы, цифры и символ подчёркивания")
    @Text("Value may only contain ASCII uppercase letters, digits and underscore")
    String invalidUid(Object... args);

    @Ru("Сложность сценария должна быть в диапазоне [0..1]")
    @Text("Script difficulty must be in range [0..1]")
    String difficultyInvalid(Object... args);

    @Ru("Максимум не может быть меньше минимума")
    @Text("Max must not be less than min")
    String maxNotLessThanMin(Object... args);

    @Ru("Автор с индексом {0} пустой")
    @Text("Author at index {0} is empty")
    String authorEmpty(Object... args);

    @Ru("Некорректный идентификатор: {0}")
    @Text("Invalid ID: {0}")
    String invalidId(Object... args);

    @Ru("Ссылка на неизвестный объект: {0}")
    @Text("Unknown reference: {0}")
    String unknownReference(Object... args);

    @Ru("Ссылка не может указывать сама на себя")
    @Text("Reference must not point to itself")
    String selfReference(Object... args);

    @Ru("Метка времени должна быть позже предыдущей метки")
    @Text("Tick timestamp must be later than previous tick")
    String timelineOrder(Object... args);

    @Ru("Временная шкала должна использовать либо только время, либо только дату и время")
    @Text("Timeline must use either time-only or date-time values consistently")
    String timelineFormatMixed(Object... args);

    @Ru("Соединение между {0} и {1} уже определено способом {2}")
    @Text("Connection between {0} and {1} is already defined by way {2}")
    String wayDuplicate(Object... args);

    @Ru("Позиция ({0}, {1}) выходит за границы сетки {2}x{3}")
    @Text("Position ({0}, {1}) is outside scene grid {2}x{3}")
    String locationOutOfBounds(Object... args);

    @Ru("Ячейка сцены уже занята локацией {0}")
    @Text("Scene cell is already occupied by location {0}")
    String locationCellOccupied(Object... args);

    @Ru("Некорректная цель раскрытия: {0}")
    @Text("Invalid uncover target: {0}")
    String uncoverTargetInvalid(Object... args);

    @Ru("Не удалось получить список ресурсов пакета сценария: {0}")
    @Text("Failed to list script package resources: {0}")
    String packageListError(Object... args);

    @Ru("Неожиданный ресурс пакета сценария: {0}")
    @Text("Unexpected script package resource: {0}")
    String unexpectedResource(Object... args);

    @Ru("Отсутствует обязательный ресурс пакета сценария: {0}")
    @Text("Required script package resource is missing: {0}")
    String requiredResourceMissing(Object... args);

    @Ru("Не удалось прочитать {0}: {1}")
    @Text("Failed to read {0}: {1}")
    String sourceReadError(Object... args);

    @Ru("Отсутствует обязательное изображение сущности: {0}")
    @Text("Required entity image is missing: {0}")
    String entityImageMissing(Object... args);

    @Ru("Для действия {0} необходимо указать цель")
    @Text("Strategy target is required for {0}")
    String strategyTargetRequired(Object... args);

    @Ru("Для EXAMINATION цель должна быть не указана")
    @Text("Strategy target must be omitted for EXAMINATION")
    String strategyTargetUnexpected(Object... args);

    @Ru("Фокус стратегии должен содержать хотя бы один идентификатор")
    @Text("Strategy focus must contain at least one ID")
    String strategyFocusRequired(Object... args);

    @Ru("Фокус содержит {0} идентификаторов при допустимом лимите {1}")
    @Text("Focus contains {0} IDs but focus limit is {1}")
    String strategyFocusLimit(Object... args);

    @Ru("Результирующая улика отсутствует в таблице {0}")
    @Text("Result clue is not present in the {0} clue table")
    String strategyResultTableMissing(Object... args);

    @Ru("Результирующая улика не связана с целью {0}")
    @Text("Result clue is not linked to target {0}")
    String strategyResultTargetUnlinked(Object... args);

    @Ru("Улика поиска не указана ни у одной локации или персонажа")
    @Text("Search clue is not listed in any location or personage clues")
    String searchClueUnlinked(Object... args);

    @Ru("Улика допроса не указана ни у одного персонажа")
    @Text("Interrogation clue is not listed in any personage clues")
    String interrogationClueUnlinked(Object... args);

    @Ru("Улика недоступна для обнаружения")
    @Text("Clue is not discoverable via search, interrogation, examination, auto-discovery or uncover")
    String clueUndiscoverable(Object... args);

    @Ru("Формула условия '{0}' некорректна: {1}")
    @Text("Condition '{0}' formula is invalid: {1}")
    String conditionFormulaInvalid(Object... args);

    @Ru("Ссылка на неизвестное условие")
    @Text("Unknown condition reference")
    String unknownCondition(Object... args);

    @Ru("Имя условия не может быть пустым")
    @Text("Condition name must not be blank")
    String conditionNameInvalid(Object... args);

    @Ru("Рейтинг фокусируемой улики должен быть в диапазоне [0..12]")
    @Text("Focused clue rate must be in range [0..12]")
    String rateInvalid(Object... args);

    @Ru("Прозрачность PnP должна быть в диапазоне [0..1]")
    @Text("PnP opacity must be in range [0..1]")
    String pnpOpacityInvalid(Object... args);

    @Ru("Неподдерживаемый оператор отрисовки PnP")
    @Text("Unsupported PnP draw operator")
    String pnpDrawUnknown(Object... args);

    @Ru("Некорректный путь ресурса PnP: {0}")
    @Text("Invalid PnP resource path: {0}")
    String pnpResourceInvalid(Object... args);

    @Ru("Ресурс PnP не найден: {0}")
    @Text("PnP resource is missing: {0}")
    String pnpResourceMissing(Object... args);

    @Ru("Значение не может быть отрицательным")
    @Text("Value must not be negative")
    String nonNegative(Object... args);

    @Ru("Значение должно быть конечным числом")
    @Text("Value must be finite")
    String finiteValueRequired(Object... args);

    @Ru("Значение должно быть задано в формате #RRGGBB")
    @Text("Value must use #RRGGBB format")
    String colorInvalid(Object... args);
}
