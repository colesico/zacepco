<script>
  import { link } from 'svelte-spa-router';
  import ScriptCard from './ScriptCard.svelte';

  let {
    scripts = [],
    addUrl = '/scripts/add'
  } = $props();

  $effect(() => {
    console.log('Scripts: %o', scripts);
  });
</script>

{#if scripts.length === 0}
  <div>
    Сценариев не найдено.
    <a class="link-primary" href={addUrl} use:link>Добавить сценарий</a>
  </div>
{:else}
  <div class="script-list mt-3">
    {#each scripts as script (script.id)}
      <ScriptCard {script} />
    {/each}
  </div>
{/if}

<style>
  .script-list {
    display: flex;
    flex-direction: column;
    gap: 0.75rem;
  }
</style>