<script>
  import { push } from 'svelte-spa-router';
  import { tick } from 'svelte';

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


  $effect(() => {
    async function loadData() {
      loading = true;
      error = null;
      try {
        const c = await investigationApi.findInvestigationContext(id,true);
        console.log(c);
        context = c;
      } catch (ex) {
        error = ex.data;
      } finally {
        loading = false;
      }
    }
    loadData();
  });
</script> 