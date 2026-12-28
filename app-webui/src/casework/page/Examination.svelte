<script>
  import { push } from 'svelte-spa-router';
  import { pop } from 'svelte-spa-router';
  import { tick } from 'svelte';

  import { resetInvestigationScroll } from './Investigation.svelte';

  import UiErrorMessage from '@core/widget/UiErrorMessage.svelte';
  import UiLoadingIndicator from '@core/widget/UiLoadingIndicator.svelte';
  import * as investigationApi from '../api/InvestigationApi.js';
  import InspectionForm from '../widget/InspectionForm.svelte';
  import InspectionResult from '../widget/InspectionResult.svelte';

  let { params = {} } = $props();
  const investigationId = $derived(params.investigationId);

  let error = $state(null);
  let loading = $state(true);
  let context = $state(null);

  let inspectionResult = $state(null);
  let inspectionResultModal = $state(null);

  const budget = $derived(context?.investigation?.state?.budget ?? 0);
  const isInvestigationOpen = $derived(
    context?.investigation?.status === 'OPEN'
  );

  const examinationAvailable = $derived(
    context?.investigation?.state?.examinationAvailable ?? true
  );

  // Examination clues declared in the script, filtered by discovered flag
  const exposedClues = $derived.by(() => {
    const examClues = context?.script?.investigation?.examination?.clues ?? {};
    const cluesState = context?.investigation?.state?.clues ?? {};
    return Object.keys(examClues).filter(
      (cid) => cluesState[cid]?.discovered === true
    );
  });

  // Result codes that trigger navigation back to the investigation screen on modal close
  const RESULT_ON_CLOSE_CODES = new Set([
    'INSUFFICIENT_BUDGET',
    'CLUES_EXHAUSTED',
    'EXAMINATION_UNPRODUCTIVE',
    'EXAMINATION_SUPERFICIAL',
    'EXAMINATION_CLUE'
  ]);

  async function handleExamination(focus, dice) {
    loading = true;
    error = null;
    try {
      const r = await investigationApi.examine(investigationId, focus, dice);
      console.log('[Examination] result: ', r);
      inspectionResult = r;
      await tick();
      inspectionResultModal?.show();
    } catch (ex) {
      error = ex.data;
    } finally {
      loading = false;
    }
  }

  function goBack() {
    pop();
  }

  $effect(() => {
    let cancelled = false;

    async function loadData() {
      loading = true;
      error = null;
      try {
        const c = await investigationApi.findInvestigationContext(investigationId);
        if (cancelled) return;
        context = c;
      } catch (ex) {
        if (cancelled) return;
        error = ex.data;
        context = null;
      } finally {
        if (!cancelled) loading = false;
      }
    }

    loadData();

    return () => {
      cancelled = true;
    };
  });

  function onCloseResult(res) {
    console.log('[InspectionResult] closed:', res);
    if (RESULT_ON_CLOSE_CODES.has(res?.code)) {
      resetInvestigationScroll();
      push(`/investigation/${investigationId}`);
    }
  }
</script>

<div class="container">
  <UiLoadingIndicator {loading} />
  <UiErrorMessage {error} />

  {#if context}
    <h1 class="mb-3">
      Экспертиза
    </h1>

    {#if !isInvestigationOpen}
      <div class="alert alert-danger py-2 px-3 mb-3" role="alert">
        <i class="fas fa-lock me-2"></i>Дело закрыто. Следственные действия недоступны.
      </div>
    {/if}

    {#if isInvestigationOpen && budget > 0 && examinationAvailable}
      <div class="mb-4">
        <InspectionForm {context} inspectionType="EXAMINATION" onInspect={handleExamination} />
      </div>
    {/if}

    {#if exposedClues.length}
      <h2 class="mt-4">Выявленные улики</h2>

      <div class="row row-cols-2 row-cols-sm-3 row-cols-md-4 g-3 mb-4">
        {#each exposedClues as clueId}
          {@const clue = context.script.crime.clues[clueId]}
          {@const assetId = clue?.asset ?? clueId}
          <div class="col">
            <div class="card h-100 border-0 bg-light shadow-sm position-relative">
              <div class="ratio ratio-1x1 card-img-top overflow-hidden rounded-top">
                <img
                  src="/casework/script/images/thumb/{context.investigation.scriptId}/{assetId}"
                  alt={clue?.name ?? clueId}
                  class="object-fit-cover"
                  loading="lazy"
                />
              </div>
              <span
                class="badge text-bg-secondary position-absolute top-0 start-0 m-1"
                style="font-size: 0.7em; z-index: 2;"
              >
                {clueId}
              </span>
              <div class="card-body p-2 text-center">
                <div class="fw-semibold text-break mb-1">
                  {clue?.name ?? clueId}
                </div>
                {#if clue?.description}
                  <p class="small text-muted mb-0 text-break">
                    {clue.description}
                  </p>
                {/if}
              </div>
            </div>
          </div>
        {/each}
      </div>
    {:else if !examinationAvailable}
      <p class="text-muted fst-italic mb-3">Экспертных заключений не получено</p>
    {/if}

    <button class="btn btn-outline-secondary mb-3" onclick={goBack}>
      ← Вернуться
    </button>
  {/if}

  {#if inspectionResult}
    <InspectionResult bind:this={inspectionResultModal} {inspectionResult} {context} onClose={onCloseResult} />
  {/if}
</div>
