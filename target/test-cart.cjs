const {chromium}=require('./hero-tools/node_modules/playwright-core'),fs=require('fs');
const read=f=>fs.readFileSync('src/main/resources/templates/'+f+'.html','utf8');
(async()=>{
const browser=await chromium.launch({channel:'chrome',headless:true});
try{
const page=await browser.newPage();
const html=read('index').replace(/<section th:replace=.*?<\/section>/,read('fragments/products')).replace(/<nav .*?<\/nav>/,read('fragments/navbar').replace(/<form[^]*?<\/form>/g,'')).replace(/<link .*?fonts.*?>/g,'').replace(/th:(src|href|poster)="@\{\/?(.*?)\}"/g,'$1="$2"');
fs.writeFileSync('target/hero-test.html',html.replace('<head>','<head><base href="../src/main/resources/static/">'));
await page.goto(require('url').pathToFileURL(process.cwd()+'/target/hero-test.html').href);
page.setDefaultTimeout(4000);
for(const width of [1440,390]){
await page.setViewportSize({width,height:840});
await page.evaluate(()=>scrollTo(0,document.body.scrollHeight));
const add=page.locator('.add-cart').first();
await page.mouse.move(2,2);
await page.waitForTimeout(300);
console.log(width,await add.evaluate(b=>getComputedStyle(b).opacity));
await page.locator('.product').first().hover();
await page.waitForTimeout(300);
console.log(await add.evaluate(b=>[getComputedStyle(b).opacity,getComputedStyle(b).backgroundColor,b.offsetTop,b.offsetLeft]));
await add.click();
if(width===390)await page.locator('#hamburger').click();
await page.locator('.cart-open:visible').click();
console.log(await page.locator('.cart-dialog[open]').innerText());
await page.locator('.cart-items button').click();
console.log(await page.locator('.cart-dialog strong').innerText());
await page.keyboard.press('Escape');
}}finally{await browser.close()}
})();


