<script>
  import { push } from 'svelte-spa-router';

  import UiErrorMessage from '@core/widget/UiErrorMessage.svelte';
  import UiLoadingIndicator from '@core/widget/UiLoadingIndicator.svelte';
  import * as investigationApi from '../api/InvestigationApi.js';

  let { params = {} } = $props();
  const id = $derived(params.id);

  let error = $state(null);
  let loading = $state(true);
  let context = $state(null);

  const isInvestigationClosed = $derived(
    context?.investigation?.status === 'CLOSED'
  );

  const answers = $derived(context?.answers ?? null);
  const script = $derived(context?.script ?? null);

  function getEntityName(entityId) {
    if (!script || !entityId) return entityId;
    const name =
      script.crime?.personages?.[entityId]?.name ||
      script.crime?.scene?.locations?.[entityId]?.name ||
      script.crime?.clues?.[entityId]?.name ||
      formatTimestamp(script.crime?.timeline?.[entityId]?.timestamp);

    return name ? `${name} (${entityId})` : entityId;
  }

  function formatTimestamp(ts) {
    if (!ts) return '';
    const timePart = ts.split('T')[1];
    return timePart ? timePart.slice(0, 5) : ts;
  }

  function formatInspectionType(type) {
    const map = {
      INTERROGATION: 'Допрос',
      SEARCH: 'Обыск',
      EXAMINATION: 'Экспертиза'
    };
    return map[type] ?? type;
  }

  const timelineTicks = $derived.by(() => {
    const tl = script?.crime?.timeline;
    if (!tl) return [];
    return Object.values(tl).sort((a, b) =>
      a.timestamp.localeCompare(b.timestamp)
    );
  });

  const personagesList = $derived.by(() => {
    const pLogs = answers?.personages;
    if (!pLogs) return [];
    return Object.values(pLogs).map((pLog) => ({
      id: pLog.id,
      name: getEntityName(pLog.id),
      log: pLog.log ?? {}
    }));
  });

  const detectiveScores = $derived.by(() => {
    const states = context?.investigation?.state?.detectives ?? {};
    const detectives = context?.script?.investigation?.detectives ?? {};
    return Object.entries(states)
      .map(([detId, stateInfo]) => ({
        id: detId,
        name: detectives[detId]?.name ?? detId,
        points: stateInfo?.points ?? 0
      }))
      .sort((a, b) => b.points - a.points);
  });

  $effect(() => {
    async function loadData() {
      loading = true;
      error = null;
      try {
        const c = await investigationApi.findInvestigationContext(id, true);
        context = c;
      } catch (ex) {
        error = ex?.data ?? ex;
      } finally {
        loading = false;
      }
    }
    loadData();
  });
</script>

<div class="container answers-page pb-5">
  <UiLoadingIndicator {loading} />
  <UiErrorMessage {error} />

  {#if context}
    <div class="d-flex justify-content-between align-items-center gap-3 mb-3">
      <h1 class="mb-0 fs-3">{script.metainfo.title} — Разбор дела</h1>

      <span class="badge text-bg-secondary">
        {script.metainfo.uid}
      </span>
    </div>

    {#if !isInvestigationClosed}
      <div class="alert alert-warning" role="alert">
        <i class="fas fa-exclamation-triangle me-2"></i>
        Расследование ещё не завершено. Завершите дело, чтобы просмотреть ответы.
      </div>
    {:else if answers}
      <!-- 1. Фабула -->
      <section class="mb-4">
        <h2 class="h4 mb-2">
          <i class="fas fa-book-open text-muted me-2"></i>Фабула преступления
        </h2>
        <div class="card shadow-sm">
          <div class="card-body">
            <p class="card-text mb-0" style="white-space: pre-line;">
              {answers.fabula}
            </p>
          </div>
        </div>
      </section>

      <!-- 2. Рекомендуемая стратегия -->
      {#if answers.strategy?.length}
        <section class="mb-4">
          <h2 class="h4 mb-2">
            <i class="fas fa-chart-diagram text-muted me-2"></i>Рекомендуемая стратегия
          </h2>
          <div class="list-group shadow-sm">
            {#each answers.strategy as step, index (index)}
              <div class="list-group-item d-flex flex-column flex-md-row justify-content-between align-items-md-center gap-2">
                <div>
                  <span class="badge text-bg-primary me-2">Шаг {index + 1}</span>
                  <span class="fw-semibold">{formatInspectionType(step.inspection)}:</span>
                  <span>{getEntityName(step.target)}</span>

                  {#if step.focus?.length}
                    <div class="small text-muted mt-1">
                      Фокус:
                      {#each step.focus as focusId (focusId)}
                        <span class="badge text-bg-light border me-1">
                          {getEntityName(focusId)}
                        </span>
                      {/each}
                    </div>
                  {/if}
                </div>

                {#if step.result}
                  <div class="text-md-end">
                    <span class="small text-muted d-block">Результат:</span>
                    <span class="badge text-bg-warning text-dark">
                      <i class="fas fa-tag me-1"></i>
                      {getEntityName(step.result)}
                    </span>
                  </div>
                {/if}
              </div>
            {/each}
          </div>
        </section>
      {/if}

      <!-- 3. Логи персонажей -->
      {#if personagesList.length && timelineTicks.length}
        <section class="mb-4">
          <h2 class="h4 mb-2">
            <i class="fas fa-clock-rotate-left text-muted me-2"></i>Хронология и логи персонажей
          </h2>
          <div class="table-responsive shadow-sm rounded border">
            <table class="table table-bordered table-hover align-middle mb-0">
              <thead class="table-light">
                <tr>
                  <th style="width: 110px;">Время</th>
                  {#each personagesList as personage (personage.id)}
                    <th>
                      <div class="d-flex align-items-center gap-2">
                        <img
                          src="/casework/script/images/thumb/{context.investigation.scriptId}/{personage.id}"
                          alt={personage.name}
                          class="rounded object-fit-cover border"
                          style="width: 28px; height: 28px;"
                        />
                        <span>{personage.name}</span>
                      </div>
                    </th>
                  {/each}
                </tr>
              </thead>
              <tbody>
                {#each timelineTicks as tick (tick.id)}
                  <tr>
                    <td class="fw-semibold text-nowrap bg-light">
                      {formatTimestamp(tick.timestamp)}
                      <span class="text-muted small d-block">{tick.id}</span>
                    </td>
                    {#each personagesList as personage (personage.id)}
                      {@const entry = personage.log[tick.id]}
                      <td>
                        {#if entry}
                          <div>
                            <i class="fas fa-location-dot text-secondary me-1"></i>
                            <span>{getEntityName(entry.location)}</span>
                          </div>
                          {#if entry.clues?.length}
                            <div class="mt-1 d-flex flex-wrap gap-1">
                              {#each entry.clues as clueId (clueId)}
                                <span class="badge text-bg-warning text-dark">
                                  <i class="fas fa-tag me-1"></i>
                                  {getEntityName(clueId)}
                                </span>
                              {/each}
                            </div>
                          {/if}
                        {:else}
                          <span class="text-muted">—</span>
                        {/if}
                      </td>
                    {/each}
                  </tr>
                {/each}
              </tbody>
            </table>
          </div>
        </section>
      {/if}

      <section class="mb-4">
        <h2 class="h4 mb-2">
          <i class="fas fa-star text-muted me-2"></i>Заработанные очки детективов
        </h2>
        <div class="card shadow-sm">
          <div class="list-group list-group-flush">
            {#each detectiveScores as detective, index (detective.id)}
              {@const isLeader = index === 0 && detective.points > 0}
              <div class="list-group-item d-flex align-items-center gap-3 {isLeader ? 'bg-warning bg-opacity-10' : ''}">
                <span class="badge text-bg-secondary flex-shrink-0">#{index + 1}</span>
                <img
                  src="/casework/script/images/thumb/{context.investigation.scriptId}/{detective.id}"
                  alt={detective.name}
                  class="rounded object-fit-cover border"
                  style="width: 40px; height: 40px;"
                />
                <div class="d-flex flex-column flex-grow-1">
                  <span class="fw-semibold">{detective.name}</span>
                  {#if isLeader}
                    <span class="badge text-bg-warning text-dark align-self-start mt-1">
                      Лучший детектив
                    </span>
                  {/if}
                </div>
                <div class="fw-bold text-nowrap">{detective.points} очк.</div>
              </div>
            {:else}
              <div class="list-group-item text-muted">Нет данных по детективам.</div>
            {/each}
          </div>
        </div>
      </section>
    {/if}

    <!-- Кнопка возврата в самом низу -->
    <div class="mt-4">
      <button
        type="button"
        class="btn btn-outline-secondary"
        onclick={() => push(`/investigation/${id}`)}
      >
        <i class="fas fa-arrow-left me-2"></i>К делу
      </button>
    </div>
  {/if}
</div>
