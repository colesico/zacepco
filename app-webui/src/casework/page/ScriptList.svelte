<script>

  import * as scriptApi from "../api/ScriptApi.js";

  import { link } from 'svelte-spa-router';
  
  import UiErrorMessage from "@core/widget/UiErrorMessage.svelte"
  import UiLoadingIndicator from "@core/widget/UiLoadingIndicator.svelte"
  import UiLocalMenu from "@core/widget/UiLocalMenu.svelte";
  import UiLocalMenuItem from "@core/widget/UiLocalMenuItem.svelte";
  
  
  import ScriptScroll from "@casework/widget/ScriptScroll"

  let error = $state(null);
  let loading = $state(true);
  
  let scripts = $state([]);
  let canCreate = $state(false);
  
  $inspect(error); 
  $inspect(scripts); 


  $effect(() => {
    async function loadData() {
      try {
        scripts = await scriptApi.listScripts(100,0);
        canCreate = await scriptApi.canCreateScript();
      } catch (ex) {
        error = ex.data;
      } finally {
        loading = false;
      }
    }

    loadData();
  });
  
</script>


<div class="container">
  <UiLoadingIndicator {loading} />
  <UiErrorMessage {error} />
  {#if canCreate}
    <UiLocalMenu>
      <UiLocalMenuItem
        icon="fas fa-folder-plus"
        title="Регистрация сценария в реестре"
        caption="Добавить сценарий"
        href="/script/add"
      />
    </UiLocalMenu>
  {/if}
  <h1>Сценарии</h1>
  <ScriptScroll {scripts} {canCreate} />
</div>

<style>
</style>