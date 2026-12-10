import { readFileSync, writeFileSync } from 'node:fs';

const [listPath, readmePath] = process.argv.slice(2);
const START = '<!-- patches:start -->';
const END = '<!-- patches:end -->';
const appNames = {
	'com.google.android.apps.youtube.music': 'YouTube Music',
	'com.google.android.youtube': 'YouTube',
};
const header = '| Patch | Description | Target version |\n|:--|:--|:--|';

const readme = readFileSync(readmePath, 'utf8');
const start = readme.indexOf(START);
const end = readme.indexOf(END);
if (start < 0 || end < start) {
	console.log(`${readmePath} has no ${START} ... ${END} section, leaving it as it is`);
	process.exit(0);
}

const { patches } = JSON.parse(readFileSync(listPath, 'utf8'));
const cell = (text) => text.replaceAll('|', '\\|').replaceAll('\n', ' ');
const target = (versions) =>
	!versions?.length ? 'ALL' : versions.length === 1 ? versions[0] : `${versions[0]} ~ ${versions.at(-1)}`;
const groups = new Map();
for (const patch of patches.filter((p) => !p.hidden)) {
	if (patch.compatibility.kind !== 'packages') continue;
	for (const { package: packageName, versions } of patch.compatibility.packages) {
		groups.set(packageName, [...(groups.get(packageName) ?? []), { patch, versions }]);
	}
}

const tables = [...groups]
	.sort(([a], [b]) => (appNames[a] ?? a).localeCompare(appNames[b] ?? b))
	.map(([packageName, group]) =>
		[
			`### [${appNames[packageName] ?? packageName}](https://play.google.com/store/apps/details?id=${packageName})`,
			'<details>\n',
			header,
			...group
				.sort((a, b) => a.patch.name.localeCompare(b.patch.name))
				.map(({ patch, versions }) => `| \`${cell(patch.name)}\` | ${cell(patch.description ?? '')} | ${target(versions)} |`),
			'</details>',
		].join('\n'),
	)
	.join('\n\n');

writeFileSync(readmePath, `${readme.slice(0, start + START.length)}\n\n${tables}\n\n${readme.slice(end)}`);
