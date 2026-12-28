<script module>
 
  let investigationScrollY = 0;
  
  export function resetInvestigationScroll() {
    investigationScrollY = 0;
  }
  
</script>

<script>
  import { push } from 'svelte-spa-router';
  import { tick } from 'svelte';

  import UiErrorMessage from '@core/widget/UiErrorMessage.svelte';
  import UiLoadingIndicator from '@core/widget/UiLoadingIndicator.svelte';
  import * as investigationApi from '../api/InvestigationApi.js';
  import SceneMap from '../widget/SceneMap.svelte';
  import PersonagesBar from '../widget/PersonagesBar.svelte';
  import ExaminationCard from '../widget/ExaminationCard.svelte';
  import WayInfo from '../widget/WayInfo.svelte';

  let { params = {} } = $props();
  const id = $derived(params.id);
 
  let error = $state(null);
  let loading = $state(true);
  let context = $state(null);
  
  let wayModal = $state(null);

  const activeDetectiveId = $derived(
    context.investigation.state.activeDetectiveId
  );

  const activeDetective = $derived(
    context.script.investigation.detectives[activeDetectiveId]
  );

  const participatingDetectives = $derived(
    Object.entries(context.investigation.state.detectives ?? {}).map(
      ([detId, stateInfo]) => ({
        id: detId,
        points: stateInfo?.points ?? 0,
        ...(context.script.investigation.detectives[detId] ?? { name: detId })
      })
    )
  );

  const budget = $derived(
    context.investigation.state.budget
  );

  const isInvestigationOpen = $derived(
    context?.investigation?.status === 'OPEN'
  );

  const isInvestigationClosed = $derived(
    context?.investigation?.status === 'CLOSED'
  );

  const timelineTicks = $derived.by(() => {
    const timeline = context?.script?.crime?.timeline;
    if (!timeline) return [];
    return Object.values(timeline)
      .filter((tick) => tick)
      .sort((a, b) => (a.timestamp ?? '').localeCompare(b.timestamp ?? ''));
  });

  function formatTimestamp(ts) {
    if (!ts) return '';
    const timePart = ts.split('T')[1];
    return timePart ? timePart.slice(0, 5) : ts;
  }

  function handleLocationClick(locationId) {
    investigationScrollY = window.scrollY;
    push(`/investigation/${id}/inspection/${locationId}`);
  }

  function handlePersonageClick(personageId) {
    investigationScrollY = window.scrollY;
    push(`/investigation/${id}/inspection/${personageId}`);
  }

  function handleExaminationClick() {
    investigationScrollY = window.scrollY;
    push(`/investigation/${id}/examination`);
  }

  function handleWayClick(wayId) {
    wayModal?.open(wayId);
  }

  async function handleFinishInvestigation() {
    if (!isInvestigationOpen) return;
    loading = true;
    error = null;
    try {
      await investigationApi.updateStatus(id,'CLOSED');
	  const c = await investigationApi.findInvestigationContext(id);
      console.log(c);
      context = c;
	  resetInvestigationScroll();
	  window.scrollTo({ top: 0, behavior: 'instant' });
    } catch (ex) {
      error = ex.data;
    } finally {
      loading = false;
    }
  }

  async function handleRestartInvestigation() {
    loading = true;
    error = null;
    try {
      await investigationApi.deleteInvestigation(id);
      resetInvestigationScroll();
	  const scriptId = context.investigation.scriptId;
	  push(`/investigation/start/${scriptId}`);	
	} catch (ex) {
      error = ex.data;
    } finally {
      loading = false;
    }
  }
  
  $effect(() => {
    async function loadData() {
      loading = true;
      error = null;
      try {
        const c = await investigationApi.findInvestigationContext(id);
        console.log(c);
        context = c;

        // Restore scroll
        await tick();
        console.log('scroll=', investigationScrollY);
        window.scrollTo({ top: investigationScrollY, behavior: 'instant' });
        investigationScrollY = 0;
      } catch (ex) {
        error = ex.data;
      } finally {
        loading = false;
      }
    }
    loadData();
  });
</script>

<div class="container investigation-page">
  <UiLoadingIndicator {loading} />
  <UiErrorMessage {error} />

  {#if context}
    <h1
      class="investigation-title"
      style="display: flex; justify-content: space-between; align-items: center; gap: 1rem;"
    >
      <span class="d-inline-flex align-items-center gap-2">
        <span>{context.script.metainfo.title}</span>
        {#if context.script.metainfo.annotation}
          <button
            type="button"
            class="btn btn-sm btn-outline-secondary rounded-circle d-inline-flex align-items-center justify-content-center p-0"
            style="width: 1.2rem; height: 1.2rem; font-size: 0.75rem;"
            data-bs-toggle="modal"
            data-bs-target="#scriptAnnotationModal"
            aria-label="Аннотация сценария"
            title="Аннотация сценария"
          >
            <i class="fas fa-info"></i>
          </button>
        {/if}
      </span>
      <span
        class="badge text-bg-secondary"
        style="font-size: 0.5em; margin-left: auto; flex-shrink: 0;"
      >
        {context.script.metainfo.uid}
      </span>
    </h1>

    {#if isInvestigationClosed}
      <div class="alert alert-danger py-2 px-3 mb-3" role="alert">
        <i class="fas fa-lock me-2"></i>Дело закрыто.
        <a
          href="#/investigation/{id}/answers"
          class="alert-link ms-1"
          onclick={(e) => {
            e.preventDefault();
            push(`/investigation/${id}/answers`);
          }}
        >
          Посмотреть ответы
        </a>
      </div>
    {/if}

    <!-- Bootstrap Modal с аннотацией -->
    {#if context.script.metainfo.annotation}
      <div
        class="modal fade"
        id="scriptAnnotationModal"
        tabindex="-1"
        aria-labelledby="scriptAnnotationModalLabel"
        aria-hidden="true"
      >
        <div class="modal-dialog modal-dialog-centered">
          <div class="modal-content">
            <div class="modal-header">
              <h5 class="modal-title" id="scriptAnnotationModalLabel">
                {context.script.metainfo.title}
              </h5>
              <button
                type="button"
                class="btn-close"
                data-bs-dismiss="modal"
                aria-label="Закрыть"
              ></button>
            </div>
            <div class="modal-body">
              {context.script.metainfo.annotation}
            </div>
          </div>
        </div>
      </div>
    {/if}

    <div class="mb-2" style="flex-shrink: 0;">
      <!-- Ряд всех участвующих детективов -->
      <div class="d-flex flex-wrap align-items-stretch gap-2 mb-2">
        {#each participatingDetectives as det (det.id)}
          {@const isActive = det.id === activeDetectiveId}
          <div
            class="d-inline-flex flex-column align-items-center rounded border px-2 py-1 {isActive
              ? 'border-warning border-3 bg-warning bg-opacity-10 shadow-sm'
              : 'border-secondary border-opacity-25 bg-light opacity-75'}"
            style={isActive ? 'min-width: 88px;' : 'min-width: 72px;'}
            title={`${det.name} (Очки: ${det.points})`}
          >
            <img
              src="/casework/script/images/thumb/{context.investigation.scriptId}/{det.id}"
              alt={det.name}
              class="rounded object-fit-cover {isActive ? 'border border-2 border-warning' : 'border'}"
              style="width: {isActive ? '52px' : '44px'}; height: {isActive ? '52px' : '44px'};"
            />
            <div class="small fw-semibold text-truncate mt-1" style="max-width: 84px;">
              {det.name}
            </div>
            <div class="badge text-bg-light text-dark border mt-1">Очки: {det.points}</div>
          </div>
        {/each}
      </div>

      <!-- Строка под рядом детективов: Текущий ход и Бюджет -->
      <div class="d-flex flex-wrap align-items-center gap-3 small">
        <div class="d-inline-flex align-items-center gap-1">
          <span class="text-muted">Текущий ход:</span>
          <span class="fw-semibold">{activeDetective.name}</span>
        </div>

        <div class="d-inline-flex align-items-center gap-1">
          <i class="fas fa-coins text-muted"></i>
          <span class="text-muted">Бюджет:</span>
          <span class="fw-semibold">{budget ?? '—'}</span>
        </div>
      </div>
    </div>

    <h2 class="mb-1">{context.script.crime.scene.name}</h2>
    <div class="scene-map-wrapper">
      <SceneMap {context} onLocationClick={handleLocationClick} onWayClick={handleWayClick} />
    </div>

    <WayInfo bind:this={wayModal} {context} />

    <h2 class="mb-1">Персонажи</h2>
    <PersonagesBar {context} onPersonageClick={handlePersonageClick} />

    <h2 class="mt-3 mb-2">Экспертиза</h2>
    <div class="mb-4">
      <ExaminationCard {context} onExaminationClick={handleExaminationClick} />
    </div>

    <h2 class="mt-3 mb-2">Таймлайн</h2>
    <div class="mb-4 overflow-auto">
      <div class="d-flex flex-nowrap gap-2 pb-2">
        {#each timelineTicks as tick (tick.id)}
          <div class="card flex-shrink-0 text-center" style="min-width: 72px;">
            <div class="card-body py-1 px-2">
              <div class="fw-semibold">{tick.id}</div>
              <div class="text-muted small">{formatTimestamp(tick.timestamp)}</div>
            </div>
          </div>
        {:else}
          <span class="text-muted">Таймлайн не задан</span>
        {/each}
      </div>
    </div>

    <h2 class="mt-3 mb-2">Управление</h2>
    <div class="d-flex flex-wrap gap-2 mb-4">
      <button
        type="button"
        class="btn btn-outline-danger"
        disabled={!isInvestigationOpen || loading}
        onclick={handleFinishInvestigation}
      >
        <i class="fas fa-flag-checkered me-2"></i>Завершить расследование
      </button>

      <button
        type="button"
        class="btn btn-outline-secondary"
        disabled={loading}
        onclick={handleRestartInvestigation}
      >
        <i class="fas fa-rotate-right me-2"></i>Перезапустить расследование
      </button>
    </div>
  {/if}
</div>

<style>
  .investigation-page {
    display: flex;
    flex-direction: column;
    flex: 1 1 auto;
    min-height: 0;
    box-sizing: border-box;
  }

  .investigation-title {
    flex-shrink: 0;
  }

  .scene-map-wrapper {
    flex: 1 1 auto;
    min-height: 0;
    width: 100%;
    display: flex;
    align-items: flex-start;
    justify-content: flex-start;
    overflow: hidden;
  }
</style>
