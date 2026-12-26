const {chromium}=require('./hero-tools/node_modules/playwright-core'),fs=require('fs');
const read=f=>fs.readFileSync('src/main/resources/templates/'+f+'.html','utf8');
(async()=>{
const browser=await chromium.launch({channel:'chrome',headless:true});
try{
const page=await browser.newPage();
const html=read('index').replace(/<nav .*?<\/nav>/,read('fragments/navbar').replace(/<form[^]*?<\/form>/g,'')).replace(/<link .*?fonts.*?>/g,'').replace(/th:(src|href|poster)="@\{\/?(.*?)\}"/g,'$1="$2"');
fs.writeFileSync('target/hero-test.html',html.replace('<head>','<head><base href="../src/main/resources/static/">'));
await page.goto(require('url').pathToFileURL(process.cwd()+'/target/hero-test.html').href);
for(const [width,height] of [[1440,820],[390,844]]){
await page.setViewportSize({width,height});
await page.locator('.scene-controls button').nth(width===390?1:0).click();
await page.waitForTimeout(1100);
console.log(await page.evaluate(()=>[document.documentElement.scrollWidth,document.querySelector('.current').currentTime,document.querySelector('.current').videoWidth]));
await page.screenshot({path:'target/screen'+width+'.jpg'});
}
await page.locator('.scene-controls button').last().click();
console.log('paused',await page.locator('.current').evaluate(v=>v.paused));
}finally{await browser.close()}
})();
