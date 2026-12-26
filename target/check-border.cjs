const {chromium}=require('./hero-tools/node_modules/playwright-core'),fs=require('fs');
const read=f=>fs.readFileSync('src/main/resources/templates/'+f+'.html','utf8');
(async()=>{
const browser=await chromium.launch({channel:'chrome',headless:true});
try{
const page=await browser.newPage();
const html=read('index').replace(/<nav .*?<\/nav>/,read('fragments/navbar').replace(/<form[^]*?<\/form>/g,'')).replace(/<link .*?fonts.*?>/g,'').replace(/th:(src|href|poster)="@\{\/?(.*?)\}"/g,'$1="$2"');
fs.writeFileSync('target/hero-test.html',html.replace('<head>','<head><base href="../src/main/resources/static/">'));
await page.goto(require('url').pathToFileURL(process.cwd()+'/target/hero-test.html').href);
for(const [width,height] of [[1440,1000],[390,844]]){
await page.setViewportSize({width,height});
for(const y of [0,60,0]){
await page.evaluate(y=>scrollTo(0,y),y);
await page.waitForTimeout(420);
console.log(width,await page.locator('.navbar').evaluate(n=>[scrollY,n.getBoundingClientRect().top,getComputedStyle(n).borderBottomColor,getComputedStyle(n.querySelector('.nav-link')).color,getComputedStyle(n.querySelector('.hamburger span')).backgroundColor]));
}}}finally{await browser.close()}
})();


