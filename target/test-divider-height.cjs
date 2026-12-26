const {chromium}=require('./hero-tools/node_modules/playwright-core'),fs=require('fs');
const read=f=>fs.readFileSync('src/main/resources/templates/'+f+'.html','utf8');
(async()=>{
const browser=await chromium.launch({channel:'chrome',headless:true});
try{
const page=await browser.newPage();
const html=read('index').replace(/<section th:replace=.*?<\/section>/,read('fragments/products')).replace(/<nav .*?<\/nav>/,read('fragments/navbar').replace(/<form[^]*?<\/form>/g,'')).replace(/<link .*?fonts.*?>/g,'').replace(/th:(src|href|poster)="@\{\/?(.*?)\}"/g,'$1="$2"');
fs.writeFileSync('target/hero-test.html',html.replace('<head>','<head><base href="../src/main/resources/static/">'));
await page.goto(require('url').pathToFileURL(process.cwd()+'/target/hero-test.html').href);
for(const [width,height] of [[1440,900],[390,844],[320,568],[844,390]]){
await page.setViewportSize({width,height});
const box=await page.locator('.salon-divider svg').boundingBox();
console.log(width,height-box.y-box.height,await page.evaluate(()=>scrollY));
}}finally{await browser.close()}
})();



