<script>
  let {
    inspectionResult = null,
    context = null,
    onClose = null,
  } = $props();

  const INSPECTION_LABELS = {
    SEARCH: 'Обыск',
    INTERROGATION: 'Допрос',
    EXAMINATION: 'Экспертиза'
  };

  let modalEl = $state(null);
  let bootstrapModal = $state(null);

  const code = $derived(inspectionResult?.code ?? '');
  const result = $derived(inspectionResult?.result ?? null);
  const scriptId = $derived(context?.investigation?.scriptId);

  const detectiveId = $derived(result?.activeDetective?.id ?? '');
  const detective = $derived(
    detectiveId ? context?.script?.investigation?.detectives?.[detectiveId] : null
  );

  const clue = $derived(result?.clue ?? null);
  const assetId = $derived(clue?.asset ?? clue?.id ?? '');

  const inspectionType = $derived(result?.inspectionType ?? '');
  const inspectionTarget = $derived(result?.inspectionTarget ?? '');
  const inspectionLabel = $derived(INSPECTION_LABELS[inspectionType] ?? inspectionType ?? '?');

  const targetName = $derived.by(() => {
    if (!inspectionTarget) return '';
    return resolveEntityName(inspectionTarget);
  });

  const detectiveFocusText = $derived.by(() => {
    const f = result?.detectiveFocus;
    const ids = Array.isArray(f?.ids) ? f.ids : [];
    const types = Array.isArray(f?.types) ? f.types : [];
    return [...ids, ...types].join(', ');
  });

  const matchedIdsText = $derived.by(() => {
    const ids = Array.isArray(result?.matchedIds) ? result.matchedIds : [];
    return ids.map(resolveEntityName).join(', ');
  });

  const matchedTypesText = $derived.by(() => {
    const types = Array.isArray(result?.matchedTypes) ? result.matchedTypes : [];
    return types.join(' ');
  });

  const unmatchedTypesText = $derived.by(() => {
    const types = Array.isArray(result?.unmatchedTypes) ? result.unmatchedTypes : [];
    return types.join(' ');
  });

  const undiscoveredFocusText = $derived.by(() => {
    const u = result?.undiscovered;
    const ids = Array.isArray(u?.ids) ? u.ids : [];
    const types = Array.isArray(u?.types) ? u.types : [];
    return [...ids, ...types].join(', ');
  });

  function resolveEntityName(id) {
    const crime = context?.script?.crime;
    if (!id || !crime) return id;
    if (id.startsWith('L')) {
      const name = crime.scene?.locations?.[id]?.name;
      return name ? `${name} (${id})` : id;
    }
    if (id.startsWith('P')) {
      const name = crime.personages?.[id]?.name;
      return name ? `${name} (${id})` : id;
    }
    if (id.startsWith('C')) {
      const name = crime.clues?.[id]?.name;
      return name ? `${name} (${id})` : id;
    }
    if (id.startsWith('T')) {
      const ts = crime.timeline?.[id]?.timestamp;
      if (ts) {
        const time = ts.split('T')[1]?.slice(0, 5) ?? ts;
        return `${time} (${id})`;
      }
      return id;
    }
    return id;
  }

  function resolveUncoveredItem(rawItem) {
    const crime = context?.script?.crime;
    const id = String(rawItem ?? '');

    if (id.startsWith('L')) {
      const loc = crime?.scene?.locations?.[id] ?? {};
      const pos = loc.pos ?? {};
      return {
        type: 'L',
        id,
        assetId: id,
        name: loc.name ?? id,
        description: loc.description ?? '',
        position: `[${pos.col ?? '?'}, ${pos.row ?? '?'}]`
      };
    }

    if (id.startsWith('P')) {
      const pers = crime?.personages?.[id] ?? {};
      return {
        type: 'P',
        id,
        assetId: id,
        name: pers.name ?? id,
        description: pers.description ?? ''
      };
    }

    if (id.startsWith('C')) {
      const c = crime?.clues?.[id] ?? {};
      return {
        type: 'C',
        id,
        assetId: c.asset ?? id,
        name: c.name ?? id,
        description: c.description ?? ''
      };
    }

    if (id.startsWith('W')) {
      const way = crime?.scene?.ways?.[id] ?? {};
      const locs = way.locations ?? [];
      const fromId = locs[0] ?? '?';
      const toId = locs[1] ?? '?';
      return {
        type: 'W',
        id,
        fromId,
        toId,
        fromName: resolveEntityName(fromId),
        toName: resolveEntityName(toId),
        description: way.description ?? ''
      };
    }

    return { type: 'OTHER', id };
  }

  const uncoveredItems = $derived(
    Array.isArray(clue?.uncovers) ? clue.uncovers.map(resolveUncoveredItem) : []
  );

  // Регистрация bootstrap-инстанса и подписка на закрытие
  $effect(() => {
    if (!modalEl || typeof window === 'undefined' || !window.bootstrap) return;

    bootstrapModal = window.bootstrap.Modal.getOrCreateInstance(modalEl);

    const handler = () => {
      onClose?.(inspectionResult);
    };

    modalEl.addEventListener('hidden.bs.modal', handler);

    return () => {
      modalEl.removeEventListener('hidden.bs.modal', handler);
    };
  });

  export function show() {
    bootstrapModal?.show();
  }

  export function hide() {
    bootstrapModal?.hide();
  }

  function handleClose() {
    hide();
  }
</script>

<div
  bind:this={modalEl}
  class="modal fade"
  tabindex="-1"
  aria-labelledby="inspectionResultModalLabel"
  aria-hidden="true"
>
  <div class="modal-dialog modal-dialog-centered">
    <div class="modal-content">
      <div class="modal-header">
        <h5 class="modal-title" id="inspectionResultModalLabel">
          {inspectionLabel}{targetName ? ` ${targetName}` : ''}
        </h5>
      </div>

      <div class="modal-body">
        <div class="d-flex flex-wrap align-items-center gap-2 mb-3">
          {#if detectiveId}
            <span class="d-inline-flex align-items-center gap-2">
              {#if scriptId}
                <img
                  src="/casework/script/images/thumb/{scriptId}/{detectiveId}"
                  alt={detective?.name ?? detectiveId}
                  class="rounded border text-muted flex-shrink-0"
                  style="width: 32px; height: 32px; object-fit: cover;"
                />
              {/if}
              <span class="fw-semibold">{detective?.name ?? detectiveId}</span>
            </span>
            <span class="text-muted">·</span>
          {/if}
          <span>Фокус: <strong>{detectiveFocusText || '—'}</strong></span>
          {#if result?.dice != null}
            <span class="text-muted">·</span>
            <span>2D6: <strong>{result.dice}</strong></span>
          {/if}
        </div>

        {#if result?.budgetSpend != null || result?.currentBudget != null}
          <div class="mb-2 d-flex align-items-center gap-2">
            <i class="fa-solid fa-coins text-success"></i>
            <span>
              Потрачено бюджета: <strong>{result?.budgetSpend ?? 0}</strong>, остаток: <strong>{result?.currentBudget ?? 0}</strong>
            </span>
          </div>
        {/if}

        {#if result?.awardedPoints != null}
          <div class="mb-2 d-flex align-items-center gap-2">
            <i class="fa-solid fa-medal text-warning"></i>
            <span>Начислено очков: <strong>{result.awardedPoints}</strong></span>
          </div>
        {/if}

        {#if code === 'INVALID_D12'}
          <p class="mb-0 alert alert-danger">
            Неверное значение 2D6
          </p>
        {:else if code === 'FOCUS_LIMIT_EXCEEDED'}
          <p class="mb-0 alert alert-danger">
            В фокусе детектива слишком много элементов ({result?.itemsCount}), максимум: {result?.focusLimit}
          </p>
        {:else if code === 'FOCUS_IDS_REQUIRED'}
          <p class="mb-0 alert alert-danger">
            Требуется указать минимум
            <strong>{result.minItems}</strong>
            ID в фокусе детектива.
          </p>
        {:else if code === 'UNDISCOVERED_FOCUS'}
          <p class="mb-0 alert alert-danger">
            В фокусе детектива нельзя указывать ранее не открытые сущности: <strong>{undiscoveredFocusText}</strong>.
          </p>
        {:else if code === 'INSUFFICIENT_BUDGET'}
          <p class="mb-0 alert alert-danger">
            Недостаточно бюджета расследования
          </p>
        {:else if code === 'CLUES_EXHAUSTED'}
          <p class="mb-0 alert alert-info">
            Этот источник улик исчерпан
          </p>
        {:else if code === 'SEARCH_UNPRODUCTIVE'}
          <p class="mb-0 alert alert-warning">
            Обыск не результативен
          </p>
          <p>
            В источнике нет доступных улик по текущим условиям поиска.
          </p>
        {:else if code === 'INTERROGATION_UNPRODUCTIVE'}
          <p class="mb-0 alert alert-warning">
            Допрос не продуктивен 
          </p>
		  <p>
			Персонаж не выдал сведений о <strong>{detectiveFocusText}</strong>.
		  </p>
        {:else if code === 'INTERROGATION_SUPERFICIAL'}
          <p class="mb-2 alert alert-warning">
            Персонаж сообщил только общую информацию
          </p>

          {#if matchedTypesText || unmatchedTypesText}
            <div class="mb-2 d-flex align-items-start gap-2">
              <i class="fa-solid fa-check text-success mt-1"></i>
              <span>
                Персонаж знает о:
                <strong class="text-success">{matchedTypesText}</strong>
                <span class="text-secondary">{unmatchedTypesText}</span>
              </span>
            </div>
          {/if}
        {:else if code === 'EXAMINATION_UNPRODUCTIVE'}
          <p class="mb-0 alert alert-warning">
            Экспертиза не продуктивна
          </p>
		  <p>
		    Не выявлено сведений о <strong>{detectiveFocusText}</strong>.
		  </p>
        {:else if code === 'EXAMINATION_SUPERFICIAL'}
          <p class="mb-2 alert alert-warning">
            Экспертиза определила только общие связи
          </p>

          {#if matchedIdsText || matchedTypesText || unmatchedTypesText}
            <div class="mb-2 d-flex align-items-start gap-2">
              <i class="fa-solid fa-link text-info mt-1"></i>
              <span>
                Выявлена связь:
                <strong class="text-success">{matchedIdsText} {matchedTypesText}</strong>
                <span class="text-secondary">{unmatchedTypesText}</span>
              </span>
            </div>
          {/if}
        {:else if code === 'SEARCH_ACCIDENTAL_CLUE' || code === 'SEARCH_FOCUSED_CLUE' || code === 'INTERROGATION_CLUE' || code === 'EXAMINATION_CLUE'}
          <p class="mb-2 alert alert-success">
            {#if code === 'SEARCH_ACCIDENTAL_CLUE'}
              Случайно обнаружена подозрительная улика
            {:else if code === 'SEARCH_FOCUSED_CLUE'}
              При обыске целенаправленно обнаружена улика
            {:else if code === 'INTERROGATION_CLUE'}
              При допросе выявлена улика
            {:else if code === 'EXAMINATION_CLUE'}
              При экспертизе выявлена улика
            {/if}
          </p>

          {#if clue}
            <div class="d-flex align-items-center gap-3 p-2 rounded border bg-light">
              <div
                class="position-relative flex-shrink-0"
                style="width: 64px; height: 64px;"
              >
                <img
                  src="/casework/script/images/thumb/{scriptId}/{assetId}"
                  alt={clue.name ?? clue.id}
                  class="w-100 h-100 rounded border object-fit-cover d-block"
                />
                <span
                  class="badge text-bg-secondary position-absolute top-0 start-0 m-1"
                  style="font-size: 0.65em; z-index: 2;"
                >
                  {clue.id}
                </span>
              </div>

              <div class="min-w-0">
                <div class="fw-semibold text-break">{clue.name ?? clue.id}</div>
                {#if clue.description}
                  <div class="small text-muted text-break">{clue.description}</div>
                {/if}
              </div>
            </div>

            {#if matchedIdsText || matchedTypesText}
              <div class="mt-3 d-flex align-items-center gap-2">
                <i class="fa-solid fa-link text-info"></i>
                <span>
                  Определяется связь с: <strong class="text-success">{matchedIdsText} {matchedTypesText}</strong>
                </span>
              </div>
            {/if}

            {#if uncoveredItems.length > 0}
              <div class="mt-3">
                <div class="mb-2 text-muted">Также выявлено:</div>
                <div class="d-flex flex-column gap-2">
                  {#each uncoveredItems as item}
                    {#if item.type === 'L' || item.type === 'C' || item.type === 'P'}
                      <div class="d-flex align-items-center gap-3 p-2 rounded border bg-light">
                        <div
                          class="position-relative flex-shrink-0"
                          style="width: 64px; height: 64px;"
                        >
                          {#if scriptId && item.assetId}
                            <img
                              src="/casework/script/images/thumb/{scriptId}/{item.assetId}"
                              alt={item.name}
                              class="w-100 h-100 rounded border object-fit-cover d-block"
                            />
                          {:else}
                            <div
                              class="w-100 h-100 rounded border bg-secondary-subtle d-flex align-items-center justify-content-center text-muted small"
                            >
                              ?
                            </div>
                          {/if}
                          <span
                            class="badge text-bg-secondary position-absolute top-0 start-0 m-1"
                            style="font-size: 0.65em; z-index: 2;"
                          >
                            {item.id}
                          </span>
                        </div>

                        <div class="min-w-0">
                          <div class="fw-semibold text-break">{item.name}</div>
                          {#if item.description}
                            <div class="small text-muted text-break">{item.description}</div>
                          {/if}
                          {#if item.type === 'L' && item.position}
                            <div class="small text-secondary mt-1">
                              Столбец и строка: <strong>{item.position}</strong>
                            </div>
                          {/if}
                        </div>
                      </div>
                    {:else if item.type === 'W'}
                      <div class="d-flex align-items-center gap-3 p-2 rounded border bg-light">
                        <div
                          class="position-relative flex-shrink-0 rounded border bg-secondary-subtle d-flex align-items-center justify-content-center text-secondary"
                          style="width: 64px; height: 64px;"
                        >
                          <i class="fa-solid fa-route fs-4 text-danger"></i>
                          <span
                            class="badge text-bg-secondary position-absolute top-0 start-0 m-1"
                            style="font-size: 0.65em; z-index: 2;"
                          >
                            {item.id}
                          </span>
                        </div>

                        <div class="min-w-0">
                          <div class="text-break">{item.fromName} <i class="fa-solid fa-arrows-left-right mx-1 text-danger"></i></div>
                          <div class="text-break">{item.toName}</div>
                          {#if item.description}
                            <div class="small text-muted text-break">{item.description}</div>
                          {/if}
                        </div>
                      </div>
                    {:else}
                      <div><strong>{item.id}</strong></div>
                    {/if}
                  {/each}
                </div>
              </div>
            {/if}
          {/if}
        {:else if code}
          <p class="mb-0 text-muted">Неизвестный код результата: {code}</p>
        {/if}
      </div>

      <div class="modal-footer">
        <button
          type="button"
          class="btn btn-primary"
          onclick={handleClose}
        >
          ОК
        </button>
      </div>
    </div>
  </div>
</div>
