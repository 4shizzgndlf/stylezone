const {chromium}=require('./hero-tools/node_modules/playwright-core'),fs=require('fs');
const read=f=>fs.readFileSync('src/main/resources/templates/'+f+'.html','utf8');
(async()=>{
const browser=await chromium.launch({channel:'chrome',headless:true});
try{
const page=await browser.newPage();
const html=read('index').replace(/<section th:replace=.*?<\/section>/,read('fragments/products')).replace(/<nav .*?<\/nav>/,read('fragments/navbar').replace(/<form[^]*?<\/form>/g,'')).replace(/<link .*?fonts.*?>/g,'').replace(/th:(src|href|poster)="@\{\/?(.*?)\}"/g,'$1="$2"');
fs.writeFileSync('target/hero-test.html',html.replace('<head>','<head><base href="../src/main/resources/static/">'));
await page.goto(require('url').pathToFileURL(process.cwd()+'/target/hero-test.html').href);
for(const [width,height] of [[1440,900],[390,844]]){
await page.setViewportSize({width,height});
await page.evaluate(()=>scrollTo(0,document.body.scrollHeight));
await page.waitForTimeout(300);
const next=page.locator('.product-controls button').last();
console.log(width,await page.locator('.product-controls span').textContent());
await next.click();
await page.waitForTimeout(800);
console.log(await page.locator('.product-controls span').textContent(),await page.evaluate(()=>document.documentElement.scrollWidth));
await page.screenshot({path:'target/products'+width+'.jpg'});
await page.locator('.product').nth(width===390?2:4).click();
console.log(await page.locator('dialog[open] h3').textContent());
await page.keyboard.press('Escape');
await page.locator('.product-controls button').first().click();
await page.waitForTimeout(800);
}}finally{await browser.close()}
})();

