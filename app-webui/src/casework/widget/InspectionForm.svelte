<script>
  let { context, inspectionType, onInspect } = $props();

  const INSPECTION_META = {
    SEARCH: {
      title: 'Обыск',
      buttonLabel: 'Обыскать',
      icon: 'fa-magnifying-glass',
      config: context.script.investigation.search,
      focusMin: 0
    },
    INTERROGATION: {
      title: 'Допрос',
      buttonLabel: 'Допросить',
      icon: 'fa-comment',
      config: context.script.investigation.interrogation,
      focusMin: 1
    },
    EXAMINATION: {
      title: 'Экспертиза',
      buttonLabel: 'Провести экспертизу',
      icon: 'fa-microscope',
      config: context.script.investigation.examination,
      focusMin: 1
    }
  };

  const currentMeta = $derived(INSPECTION_META[inspectionType]);
  const inspectionConfig = $derived(INSPECTION_META[inspectionType].config);

  const activeDetectiveId = $derived(
    context.investigation.state.activeDetectiveId
  );

  const activeDetective = $derived(
    context.script.investigation.detectives[activeDetectiveId]
  );

  const focusLimit = $derived.by(() => {
    const limits = context.investigation.state.focusLimits;
    if (!limits) return 0;
    if (inspectionType === 'SEARCH') return limits.search;
    if (inspectionType === 'INTERROGATION') return limits.interrogation;
    if (inspectionType === 'EXAMINATION') return limits.examination;
    return 0;
  });
  const focusMin = $derived(currentMeta.focusMin);
  const actionCost = $derived(inspectionConfig.cost);
  const actionPoints = $derived(inspectionConfig.points);
  const budget = $derived(context.investigation.state.budget);
  const randFactor = $derived(context.investigation.state.randFactor ?? 1);
  const isDiceFixed = $derived(randFactor < 1 / 36);

  const availableEntities = $derived.by(() => {
    const list = [];
    const invState = context.investigation.state;
    const crime = context.script.crime;

    for (const [id, pState] of Object.entries(invState.personages ?? {})) {
      if (!pState.hidden) {
        list.push({
          id,
          name: crime.personages?.[id]?.name ?? id,
          type: 'Персонаж'
        });
      }
    }

    for (const [id, lState] of Object.entries(invState.scene?.locations ?? {})) {
      if (!lState.hidden) {
        list.push({
          id,
          name: crime.scene?.locations?.[id]?.name ?? id,
          type: 'Локация'
        });
      }
    }

    for (const [id, cState] of Object.entries(invState.clues ?? {})) {
      if (cState.discovered) {
        list.push({
          id,
          name: crime.clues?.[id]?.name ?? id,
          type: 'Улика'
        });
      }
    }

    for (const [id, tData] of Object.entries(crime.timeline ?? {})) {
      const timePart = tData.timestamp ? tData.timestamp.split('T')[1]?.slice(0, 5) : '';
      list.push({
        id,
        name: timePart || id,
        type: 'Время'
      });
    }

    return list;
  });

  const FOCUS_TOKEN = /^(?:[CcLlPp](?:\?|[a-zA-Z0-9]{1,3})?|[Tt](?:\?|\d{1,3})?)$/;

  let focus = $state('');
  let dice = $state(null);

  let focusError = $state(false);
  let diceError = $state(false);

  let focusInputEl = $state(null);
  let cursorPosition = $state(0);
  let isDropdownOpen = $state(false);
  let selectedIndex = $state(0);

  $effect(() => {
    if (isDiceFixed) {
      dice = 12;
      diceError = false;
    }
  });

  const focusTokens = $derived(
    focus.split(/[ ,]+/).filter(Boolean)
  );

  const focusValid = $derived(
    focusTokens.length >= focusMin &&
      focusTokens.length <= focusLimit &&
      focusTokens.every((t) => FOCUS_TOKEN.test(t))
  );

  const diceValid = $derived(
    Number.isInteger(dice) && dice >= 2 && dice <= 12
  );

  const currentWordInfo = $derived.by(() => {
    const textBeforeCursor = focus.slice(0, cursorPosition);
    const match = textBeforeCursor.match(/([^\s,]*)$/);
    const word = match ? match[1] : '';
    const start = cursorPosition - word.length;
    return { word, start, end: cursorPosition };
  });

  const suggestions = $derived.by(() => {
    const prefix = currentWordInfo.word.toUpperCase();
    if (!prefix) return [];

    return availableEntities.filter((item) =>
      item.id.toUpperCase().startsWith(prefix)
    );
  });

  $effect(() => {
    suggestions;
    selectedIndex = 0;
  });

  function roll2D6() {
    if (isDiceFixed) return;
    dice = Math.floor(Math.random() * 6) + 1 + Math.floor(Math.random() * 6) + 1;
  }

  function handleFocusInput(e) {
    const target = e.currentTarget;
    const raw = target.value;
    const cursor = target.selectionStart ?? raw.length;
    const isAtEnd = cursor === raw.length;

    let formatted = raw.toUpperCase();

    if (isAtEnd) {
      formatted = formatted.replace(/([^\s,]{4})([^\s,])$/, '$1 $2');
    }

    const newCursor = isAtEnd ? formatted.length : cursor;

    focus = formatted;
    target.value = formatted;
    target.setSelectionRange(newCursor, newCursor);

    cursorPosition = newCursor;
    isDropdownOpen = true;
  }

  function handleFocusKeydown(e) {
    if (!isDropdownOpen || suggestions.length === 0) return;

    if (e.key === 'ArrowDown') {
      e.preventDefault();
      selectedIndex = (selectedIndex + 1) % suggestions.length;
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      selectedIndex = (selectedIndex - 1 + suggestions.length) % suggestions.length;
    } else if (e.key === 'Enter' || e.key === 'Tab') {
      e.preventDefault();
      selectSuggestion(suggestions[selectedIndex]);
    } else if (e.key === 'Escape') {
      isDropdownOpen = false;
    }
  }

  function selectSuggestion(item) {
    const { start, end } = currentWordInfo;
    const before = focus.slice(0, start);
    const after = focus.slice(end);

    const needsSpace = !after.startsWith(' ') && !after.startsWith(',');
    const inserted = item.id + (needsSpace ? ' ' : '');

    focus = before + inserted + after;
    const newCursor = before.length + inserted.length;

    isDropdownOpen = false;

    requestAnimationFrame(() => {
      if (focusInputEl) {
        focusInputEl.focus();
        focusInputEl.setSelectionRange(newCursor, newCursor);
        cursorPosition = newCursor;
      }
    });
  }

  function syncCursor(e) {
    cursorPosition = e.currentTarget.selectionStart ?? 0;
  }

  function handleSubmit(e) {
    console.log("Handle submit");

    e.preventDefault();

    focusError = !focusValid;
    diceError = !diceValid;

    if (focusError || diceError) return;

    isDropdownOpen = false;
    onInspect?.(focus, Number(dice));
  }
</script>

<!-- <h2>{currentMeta.title}</h2> -->

<div class="d-flex flex-wrap align-items-center gap-2 small text-muted mb-2">
  <span class="d-inline-flex align-items-center gap-2 text-body">
    <img
      src="/casework/script/images/thumb/{context.investigation.scriptId}/{activeDetectiveId}"
      alt={activeDetective.name}
      class="rounded border text-muted flex-shrink-0"
      style="width: 32px; height: 32px; object-fit: cover;"
    />
    <span>{activeDetective.name}</span>
  </span>
  <span>·</span>
  <span>Стоимость: <strong>{actionCost}</strong></span>
  <span>·</span>
  <span>Очки: <strong>{actionPoints}</strong></span>
  <span>·</span>
  <span title="Текущий бюджет расследования">Бюджет: <strong>{budget}</strong></span>
  <span>·</span>
  <span title="Лимит фокуса детектива">Фокус: <strong>{focusMin}-{focusLimit}</strong></span>
</div>

<div
  class="search-form-panel mb-3 p-3"
  style="background-color: #eaeaea; border: 1px solid #bdbdbd; border-radius: 0.25rem;"
>
  <form
    style="max-width: 360px;"
    novalidate
    onsubmit={handleSubmit}
  >
    <div class="mb-3 row align-items-start">
      <label for="inspect-focus-{inspectionType}" class="col-4 col-form-label">
        <span class="d-inline-flex align-items-center gap-1">
          Фокус:
          <button
            type="button"
            class="btn btn-sm btn-outline-secondary rounded-circle d-inline-flex align-items-center justify-content-center p-0"
            style="width: 1.2rem; height: 1.2rem; font-size: 0.7rem;"
            data-bs-toggle="modal"
            data-bs-target="#focusHelpModal-{inspectionType}"
            aria-label="Подсказка по формату фокуса"
            title="Подсказка по формату"
          >
            <i class="fas fa-info"></i>
          </button>
        </span>
      </label>

      <div class="col-8 position-relative">
        <input
          bind:this={focusInputEl}
          id="inspect-focus-{inspectionType}"
          type="text"
          class="form-control {focusError ? 'is-invalid' : ''}"
          placeholder="?"
          autocapitalize="characters"
          autocomplete="off"
          spellcheck="false"
          value={focus}
          oninput={handleFocusInput}
          onkeydown={handleFocusKeydown}
          onclick={syncCursor}
          onkeyup={syncCursor}
          onfocus={() => (isDropdownOpen = true)}
          onblur={() => setTimeout(() => (isDropdownOpen = false), 150)}
        />

        {#if isDropdownOpen && suggestions.length > 0}
          <ul
            class="dropdown-menu show w-100 shadow-sm py-1"
            style="max-height: 210px; overflow-y: auto; z-index: 1050; font-size: 0.875rem;"
          >
            {#each suggestions as item, idx (item.id)}
              <li>
                <button
                  type="button"
                  class="dropdown-item d-flex justify-content-between align-items-center px-2 py-1 {idx === selectedIndex ? 'active' : ''}"
                  onmousedown={(e) => {
                    e.preventDefault();
                    selectSuggestion(item);
                  }}
                >
                  <span class="text-truncate me-2">
                    <strong>{item.id}</strong>
                    <span class={idx === selectedIndex ? 'text-white-50' : 'text-muted'}>
                      — {item.name}
                    </span>
                  </span>
                </button>
              </li>
            {/each}
          </ul>
        {/if}

        {#if focusError}
          <div class="invalid-feedback">
            Неверный формат или количество элементов (от {focusMin} до {focusLimit})
          </div>
        {/if}
      </div>
    </div>

    <div class="mb-3 row align-items-start">
      <label for="inspect-dice-{inspectionType}" class="col-4 col-form-label">2D6:</label>
      <div class="col-8">
        <div class="d-flex gap-2">
          <button
            type="button"
            class="btn btn-outline-secondary"
            title={isDiceFixed ? 'Случайность отключена (randFactor < 1/36)' : 'Бросить 2D6'}
            aria-label="Бросить 2D6"
            disabled={isDiceFixed}
            onclick={roll2D6}
          >
            <i class="fas fa-dice"></i>
          </button>
          <input
            id="inspect-dice-{inspectionType}"
            type="number"
            class="form-control {diceError ? 'is-invalid' : ''}"
            placeholder="?"
            min="2"
            max="12"
            disabled={isDiceFixed}
            bind:value={dice}
          />
        </div>
        {#if diceError}
          <div class="invalid-feedback d-block">
            Введите число от 2 до 12.
          </div>
        {/if}
      </div>
    </div>

    <div class="text-end">
      <button type="submit" class="btn btn-primary">
        <i class="fas {currentMeta.icon} me-2"></i>{currentMeta.buttonLabel}
      </button>
    </div>
  </form>
</div>

<!-- Bootstrap Modal с подсказкой по формату поля «Фокус» -->
<div
  class="modal fade"
  id="focusHelpModal-{inspectionType}"
  tabindex="-1"
  aria-labelledby="focusHelpModalLabel-{inspectionType}"
  aria-hidden="true"
>
  <div class="modal-dialog modal-dialog-centered">
    <div class="modal-content">
      <div class="modal-header">
        <h5 class="modal-title" id="focusHelpModalLabel-{inspectionType}">
          Фокус детектива
        </h5>
        <button
          type="button"
          class="btn-close"
          data-bs-dismiss="modal"
          aria-label="Закрыть"
        ></button>
      </div>
      <div class="modal-body">
        <p class="mb-2">
          Укажите через пробел id сущностей или их типы (L,P,C,T):
        </p>
        <ul>
          <li>
            [L|P|C]
            + [пусто | знак '?' | 1–3 буквы/цифры]
          </li>
          <li>
            T + [пусто | знак "?" | 1–3 цифры)]
          </li>
        </ul>

        <p class="mb-1 fw-semibold">Примеры:</p>
        <ul class="mb-0">
          <li>T1 CKEY P</li>
          <li>PUSR, C</li>
          <li>L2  T? C?</li>
        </ul>
        <p class="mb-1 fw-semibold mt-1">Лимит фокуса:</p>
        Максимальное число элементов в фокусе (id или типов)
      </div>
    </div>
  </div>
</div>
