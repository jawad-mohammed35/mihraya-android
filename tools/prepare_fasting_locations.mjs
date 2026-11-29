// Usage: node tools/prepare_fasting_locations.mjs /path/to/geonames-dump
// Input: GeoNames countryInfo.txt, admin1CodesASCII.txt and the extracted cities15000.txt.
import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { gzipSync } from "node:zlib";

const directory = process.argv[2];
if (!directory) throw new Error("Supply the directory containing the three GeoNames files");

function rows(file) {
    return readFileSync(join(directory, file), "utf8").split(/\r?\n/)
        .filter(line => line && !line.startsWith("#"))
        .map(line => line.split("\t"));
}

const countries = new Map(rows("countryInfo.txt").map(([code, alpha3, , , name]) => [code, { name, alpha3 }]));
const regions = new Map(rows("admin1CodesASCII.txt").map(([key, name, ascii]) => [key, { name, ascii }]));
const cities = rows("cities15000.txt").flatMap(row => {
    const [id, name, ascii, , latitude, longitude, kind, type, code, , admin] = row;
    const population = Number(row[14]);
    const zone = row[17];
    const country = countries.get(code);
    if (kind !== "P" || type === "PPLX" || !country || !zone) return [];
    const regionKey = code + "." + admin;
    const region = regions.get(regionKey);
    const fields = [name, ascii, region?.name ?? "", region?.ascii ?? "", country.name, code,
        country.alpha3, latitude, longitude, zone];
    return [{ id, code, regionKey, region, zone, capital: type === "PPLC", population, fields }];
});
cities.sort((a, b) => Number(b.capital) - Number(a.capital) || b.population - a.population || Number(a.id) - Number(b.id));

const regionCounts = new Map();
const countryZoneCounts = new Map();
const featured = [];
for (const city of cities) {
    const fromRegion = regionCounts.get(city.regionKey) ?? 0;
    const countryZone = city.code + "/" + city.zone;
    const fromCountryZone = countryZoneCounts.get(countryZone) ?? 0;
    if (!(city.region && fromRegion < 4) && fromCountryZone >= 3) continue;
    featured.push(city.fields.join("\t"));
    regionCounts.set(city.regionKey, fromRegion + 1);
    countryZoneCounts.set(countryZone, fromCountryZone + 1);
}
const output = gzipSync(featured.join("\n") + "\n", { level: 9 });
writeFileSync(new URL("../app/src/main/assets/location/fasting-places.tsv.gz", import.meta.url), output);
