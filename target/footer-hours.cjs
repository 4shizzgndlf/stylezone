const {chromium}=require('./hero-tools/node_modules/playwright-core'),fs=require('fs');
const read=f=>fs.readFileSync('src/main/resources/templates/'+f+'.html','utf8');
(async()=>{
const browser=await chromium.launch({channel:'chrome',headless:true});
try{
const page=await browser.newPage();
let html=read('index').replace(/<section th:replace=.*?<\/section>/,read('fragments/products')).replace(/<nav .*?<\/nav>/,read('fragments/navbar').replace(/<form[^]*?<\/form>/g,'')).replace(/<link .*?fonts.*?>/g,'').replace(/th:(src|href|poster)="@\{\/?(.*?)\}"/g,'$1="$2"');
html=html.replaceAll('href="#','href="../../../../target/hero-test.html#');fs.writeFileSync('target/hero-test.html',html.replace('<head>','<head><base href="../src/main/resources/static/">'));
await page.goto(require('url').pathToFileURL(process.cwd()+'/target/hero-test.html').href);
for(const width of [1440,390]){
await page.setViewportSize({width,height:840});
await page.locator('footer .cart-open').click();
console.log(await page.locator('.cart-dialog[open] strong').innerText());
await page.keyboard.press('Escape');
await page.locator('footer a[href$="#salon"]').click();
console.log(await page.evaluate(()=>[document.documentElement.scrollWidth,...['address','.salon-divider svg','.products','footer'].map(s=>document.querySelector(s).getBoundingClientRect().top)]));
const box=await page.locator('.salon-divider svg').boundingBox();
console.log(width,box.x+box.width/2-width/2);
}}finally{await browser.close()}
})();






