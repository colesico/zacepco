import { cpSync, existsSync, mkdirSync, readdirSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const appWebUiDir = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const projectDir = resolve(appWebUiDir, '..');
const distAssetsDir = join(appWebUiDir, 'dist', 'assets');

// Add one entry for each SPA module built by Vite.
// `entry` is the Rollup input key from vite.config.js.
// `resources` is the target `webpub/app` directory in the Java module.
const spaModules = [
	{
		entry: 'casework',
		resources:
			'app-server/modules/casework-ui/src/main/resources/colesico/zacepco/casework/ui/webpub/app'
	}
	// Example for a new module:
	// {
	// 	entry: 'identity',
	// 	resources:
	// 		'app-server/modules/identity-ui/src/main/resources/colesico/zacepco/identity/ui/webpub/app'
	// }
];

if (!existsSync(distAssetsDir)) {
	console.error(`Vite build output not found: ${distAssetsDir}`);
	console.error('Run "npm run build" before copying the Web UI artifacts.');
	process.exit(1);
}

const entryFiles = new Set(spaModules.flatMap(({ entry }) => [`${entry}.js`, `${entry}.css`]));
const sharedFiles = readdirSync(distAssetsDir).filter((fileName) => !entryFiles.has(fileName));

for (const spaModule of spaModules) {
	const moduleResourcesDir = resolve(projectDir, spaModule.resources);

	copyEntryFile(spaModule.entry, 'js', moduleResourcesDir, true);
	copyEntryFile(spaModule.entry, 'css', moduleResourcesDir, false);
	sharedFiles.forEach((fileName) => copySharedFile(fileName, moduleResourcesDir));
}

console.log(`Web UI artifacts copied from ${distAssetsDir}`);

function copyEntryFile(entry, extension, moduleResourcesDir, required) {
	const fileName = `${entry}.${extension}`;
	const source = join(distAssetsDir, fileName);

	if (!existsSync(source)) {
		if (required) {
			console.error(`Missing required build output: ${source}`);
			process.exit(1);
		}
		return;
	}

	copyToDirectory(source, join(moduleResourcesDir, extension), fileName);
}

function copySharedFile(fileName, moduleResourcesDir) {
	const source = join(distAssetsDir, fileName);

	if (fileName.endsWith('.css')) {
		copyToDirectory(source, join(moduleResourcesDir, 'css'), fileName);
		return;
	}

	copyToDirectory(source, join(moduleResourcesDir, 'js'), fileName);

	if (!fileName.endsWith('.js')) {
		copyToDirectory(source, join(moduleResourcesDir, 'css'), fileName);
	}
}

function copyToDirectory(source, targetDir, fileName) {
	mkdirSync(targetDir, { recursive: true });

	const target = join(targetDir, fileName);
	cpSync(source, target, { recursive: true });
	console.log(`${source} -> ${target}`);
}
