<script>
  import Router from 'svelte-spa-router';
  import ScriptList from './page/ScriptList.svelte';
  import ScriptAdd from './page/ScriptAdd.svelte';
  import ScriptOverview from './page/ScriptOverview';
  import InvestigationStart from './page/InvestigationStart';
  import Investigation from './page/Investigation';
  import EntityInspection from './page/EntityInspection';
  import Examination from './page/Examination';
  import Answers from './page/Answers';

  
  const routes = {
    '/script': ScriptList,
    '/script/add': ScriptAdd,
    '/script/:id': ScriptOverview,
    '/investigation/start/:id': InvestigationStart,
    '/investigation/:id': Investigation,
    '/investigation/:investigationId/inspection/:entityId': EntityInspection,
    '/investigation/:investigationId/examination': Examination,
    '/investigation/:id/answers': Answers,
    '/': ScriptList
  };
  
</script>

<Router {routes}  restoreScrollState={true} />

<style>
</style>