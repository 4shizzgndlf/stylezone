const {chromium}=require('./hero-tools/node_modules/playwright-core'),fs=require('fs');
const read=f=>fs.readFileSync('src/main/resources/templates/'+f+'.html','utf8');
(async()=>{
const browser=await chromium.launch({channel:'chrome',headless:true});
try{
const page=await browser.newPage();
const html=read('index').replace(/<section th:replace=.*?<\/section>/,read('fragments/products')).replace(/<nav .*?<\/nav>/,read('fragments/navbar').replace(/<form[^]*?<\/form>/g,'')).replace(/<link .*?fonts.*?>/g,'').replace(/th:(src|href|poster)="@\{\/?(.*?)\}"/g,'$1="$2"');
fs.writeFileSync('target/hero-test.html',html.replace('<head>','<head><base href="../src/main/resources/static/">'));
await page.goto(require('url').pathToFileURL(process.cwd()+'/target/hero-test.html').href);
for(const width of [1440,390,320]){
await page.setViewportSize({width,height:840});
await page.locator('#priser').scrollIntoViewIfNeeded();
console.log(width,await page.evaluate(()=>[document.documentElement.scrollWidth,document.querySelector('.price-list').innerText]));
}}finally{await browser.close()}
})();



